import java.nio.file.*;
import java.util.*;
import javax.tools.*;
import com.sun.source.tree.*;
import com.sun.source.util.*;

/** Parse source without resolving Spring/Lombok dependencies. Never reads .env. */
class JavaCatalog {
    static String q(String s) {
        if (s == null) return "null";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "\\r").replace("\n", "\\n").replace("\t", "\\t") + "\"";
    }
    static String array(Collection<String> a) { return "[" + String.join(",", a.stream().map(JavaCatalog::q).toList()) + "]"; }
    static String compact(Object o) { return o == null ? "" : o.toString().replaceAll("\\s+", " ").trim(); }
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath();
        List<Path> paths;
        try (var stream = Files.walk(root.resolve("backend/src"))) {
            paths = stream.filter(p -> p.toString().endsWith(".java")).sorted().toList();
        }
        var compiler = ToolProvider.getSystemJavaCompiler();
        var fm = compiler.getStandardFileManager(null, null, java.nio.charset.StandardCharsets.UTF_8);
        var task = (JavacTask) compiler.getTask(null, fm, null, List.of("-proc:none"), null, fm.getJavaFileObjectsFromPaths(paths));
        var trees = Trees.instance(task);
        var output = new ArrayList<String>();
        for (CompilationUnitTree unit : task.parse()) {
            var methods = new ArrayList<String>();
            var types = new ArrayList<String>();
            var fields = new ArrayList<String>();
            String source = Files.readString(Path.of(unit.getSourceFile().toUri()));
            new TreePathScanner<Void, Void>() {
                public Void visitClass(ClassTree node, Void unused) {
                    types.add(node.getKind() + " " + node.getSimpleName() + " " + compact(node.getModifiers())
                        + (node.getExtendsClause() == null ? "" : " extends " + node.getExtendsClause())
                        + (node.getImplementsClause().isEmpty() ? "" : " implements " + compact(node.getImplementsClause())));
                    for (Tree member : node.getMembers()) if (member instanceof VariableTree v) fields.add(compact(v));
                    return super.visitClass(node, unused);
                }
                public Void visitMethod(MethodTree node, Void unused) {
                    long start = trees.getSourcePositions().getStartPosition(unit, node);
                    long end = node.getBody() == null ? trees.getSourcePositions().getEndPosition(unit, node)
                        : trees.getSourcePositions().getStartPosition(unit, node.getBody());
                    if (start < 0 || end < 0) return null;
                    var calls = new LinkedHashSet<String>();
                    var branches = new LinkedHashSet<String>();
                    var writes = new LinkedHashSet<String>();
                    var returns = new LinkedHashSet<String>();
                    var errors = new LinkedHashSet<String>();
                    if (node.getBody() != null) new TreeScanner<Void, Void>() {
                        public Void visitMethodInvocation(MethodInvocationTree n, Void u) { calls.add(compact(n.getMethodSelect())); return super.visitMethodInvocation(n,u); }
                        public Void visitIf(IfTree n, Void u) { branches.add(compact(n.getCondition())); return super.visitIf(n,u); }
                        public Void visitSwitch(SwitchTree n, Void u) { branches.add("switch " + compact(n.getExpression())); return super.visitSwitch(n,u); }
                        public Void visitAssignment(AssignmentTree n, Void u) { writes.add(compact(n)); return super.visitAssignment(n,u); }
                        public Void visitCompoundAssignment(CompoundAssignmentTree n, Void u) { writes.add(compact(n)); return super.visitCompoundAssignment(n,u); }
                        public Void visitReturn(ReturnTree n, Void u) { returns.add(compact(n.getExpression())); return super.visitReturn(n,u); }
                        public Void visitThrow(ThrowTree n, Void u) { errors.add(compact(n.getExpression())); return super.visitThrow(n,u); }
                    }.scan(node.getBody(), null);
                    String doc = trees.getDocComment(getCurrentPath());
                    methods.add("{\"name\":" + q(node.getName().toString()) + ",\"line\":" + unit.getLineMap().getLineNumber(start)
                        + ",\"signature\":" + q(compact(source.substring((int)start,(int)end)))
                        + ",\"doc\":" + q(doc) + ",\"calls\":" + array(calls) + ",\"branches\":" + array(branches)
                        + ",\"writes\":" + array(writes) + ",\"returns\":" + array(returns) + ",\"errors\":" + array(errors) + "}");
                    return super.visitMethod(node, unused);
                }
            }.scan(unit, null);
            String path = root.relativize(Path.of(unit.getSourceFile().toUri())).toString().replace('\\','/');
            output.add("{\"path\":" + q(path) + ",\"package\":" + q(unit.getPackageName().toString())
                + ",\"types\":" + array(types) + ",\"fields\":" + array(fields) + ",\"methods\":[" + String.join(",",methods) + "]}");
        }
        Files.writeString(Path.of(args[1]), "[" + String.join(",\n",output) + "]");
        fm.close();
        System.out.println("Parsed " + output.size() + " Java files");
    }
}
