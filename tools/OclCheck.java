import java.io.InputStream;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import org.tzi.use.config.Options;
import org.tzi.use.parser.ocl.OCLCompiler;
import org.tzi.use.parser.shell.ShellCommandCompiler;
import org.tzi.use.parser.use.USECompiler;
import org.tzi.use.uml.mm.MModel;
import org.tzi.use.uml.mm.ModelFactory;
import org.tzi.use.uml.ocl.expr.Evaluator;
import org.tzi.use.uml.ocl.expr.Expression;
import org.tzi.use.uml.sys.MSystem;
import org.tzi.use.uml.sys.MSystemException;
import org.tzi.use.uml.sys.soil.MEnterOperationStatement;
import org.tzi.use.uml.sys.soil.MExitOperationStatement;
import org.tzi.use.uml.sys.soil.MStatement;

/**
 * Developer tool: a headless runner over the core library of the USE tool (UML-based
 * Specification Environment, University of Bremen). It compiles a .use model, which checks the
 * OCL syntax and types, then replays a command file against it. Command lines:
 * {@code !statement} runs a USE statement (create, set, insert, operation calls, openter and
 * opexit, which check pre and postconditions); {@code check} checks every multiplicity and
 * invariant; {@code ?expression} evaluates OCL; {@code @text} prints a label.
 */
public final class OclCheck {

  private OclCheck() {
  }

  /**
   * Compiles the model and replays the commands.
   *
   * @param args the .use model and, optionally, a command file
   * @throws Exception if a file cannot be read
   */
  public static void main(String[] args) throws Exception {
    Options.doGUI = false;
    PrintWriter err = new PrintWriter(System.out, true);
    MModel model;
    try (InputStream in = Files.newInputStream(Path.of(args[0]))) {
      model = USECompiler.compileSpecification(in, args[0], err, new ModelFactory());
    }
    if (model == null) {
      System.out.println("MODEL: syntax/type errors above");
      System.exit(2);
    }
    System.out.println("MODEL OK: " + model.name() + " classes=" + model.classes().size()
        + " associations=" + model.associations().size() + " invariants="
        + model.classInvariants().size() + " prepost=" + model.prePostConditions().size());
    if (args.length < 2) {
      return;
    }
    MSystem system = new MSystem(model);
    int failures = 0;
    int lineNumber = 0;
    for (String raw : Files.readAllLines(Path.of(args[1]))) {
      lineNumber++;
      String line = raw.strip();
      if (line.isEmpty() || line.startsWith("--")) {
        continue;
      }
      if (line.startsWith("@")) {
        System.out.println(line.substring(1).strip());
      } else if (line.equals("check")) {
        boolean structure = system.state().checkStructure(err);
        boolean invariants =
            system.state().check(err, false, false, true, Collections.emptyList());
        System.out.println("  check: structure=" + (structure ? "OK" : "VIOLATED")
            + " invariants=" + (invariants ? "OK" : "VIOLATED"));
      } else if (line.startsWith("?")) {
        Expression expression = OCLCompiler.compileExpression(model, line.substring(1),
            "<expr>", err, system.varBindings());
        if (expression == null) {
          failures++;
        } else {
          System.out.println("  " + line.substring(1).strip() + "  ==>  "
              + new Evaluator().eval(expression, system.state(), system.varBindings()));
        }
      } else {
        failures += execute(model, system, line.startsWith("!") ? line.substring(1) : line,
            lineNumber, err);
      }
    }
    System.out.println("script compile failures: " + failures);
  }

  private static int execute(MModel model, MSystem system, String command, int lineNumber,
      PrintWriter err) {
    MStatement statement = ShellCommandCompiler.compileShellCommand(model, system.state(),
        system.getVariableEnvironment(), command, "line " + lineNumber, err, false);
    if (statement == null) {
      System.out.println("  COMPILE FAILED line " + lineNumber + ": " + command);
      return 1;
    }
    try {
      if (statement instanceof MEnterOperationStatement
          || statement instanceof MExitOperationStatement) {
        system.execute(statement, false, true, true);
      } else {
        system.execute(statement);
      }
    } catch (MSystemException e) {
      System.out.println("  REJECTED line " + lineNumber + ": " + e.getMessage());
    }
    return 0;
  }
}
