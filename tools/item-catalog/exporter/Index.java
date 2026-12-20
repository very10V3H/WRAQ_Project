import com.sun.source.tree.*;
import com.sun.source.util.*;
import javax.tools.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Parse only. No annotation processing, class loading or evaluation of mod code. */
public final class Index {
    public static void main(String[] args) throws Exception {
        var compiler = ToolProvider.getSystemJavaCompiler();
        var utf = StandardCharsets.UTF_8;
        var out = new PrintWriter(new OutputStreamWriter(System.out, utf));
        var files = new BufferedReader(new InputStreamReader(System.in, utf)).lines().map(Path::of).toList();
        try (var manager = compiler.getStandardFileManager(null, Locale.ROOT, utf)) {
            var task = (JavacTask) compiler.getTask(null, manager, d -> {
                if (d.getKind() == Diagnostic.Kind.ERROR) {
                    out.println("!\t" + d.getSource().getName().replace('\\','/') + "\t" + d.getLineNumber() + "\t" + d.getCode());
                }
            }, List.of("-proc:none", "--release","17"),null,manager.getJavaFileObjectsFromPaths(files));
            var pos = Trees.instance(task).getSourcePositions();
            for (var unit : task.parse()) {
                String file = unit.getSourceFile().getName().replace('\\','/');
                out.println("@\t"+file+"\t"+unit.getPackageName());
                new TreeScanner<Void,Void>() {
                    final List<String> guards=new ArrayList<>();
                    public Void visitIf(IfTree t,Void v){
                        guards.add(t.getCondition().toString());
                        scan(t.getThenStatement(),v);guards.remove(guards.size()-1);
                        if(t.getElseStatement()!=null){
                            guards.add("!"+t.getCondition());
                            scan(t.getElseStatement(),v);guards.remove(guards.size()-1);
                        }
                        return null;
                    }
                    public Void visitSwitch(SwitchTree t,Void v){
                        for(var branch:t.getCases()){
                            guards.add(t.getExpression()+"=="+branch.getExpressions());
                            scan(branch,v);guards.remove(guards.size()-1);
                        }
                        return null;
                    }
                    void emit(String kind, Tree t, Object... info) {
                        out.print(kind+"\t"+pos.getStartPosition(unit,t)+"\t"+pos.getEndPosition(unit,t));
                        for (var v : info) out.print("\t"+String.valueOf(v).replaceAll("[\\r\\n\\t]+"," "));
                        out.println();
                    }
                    public Void visitClass(ClassTree t,Void v) {
                        if(t.getSimpleName().length()==0) return null;
                        emit("C",t,t.getSimpleName(),t.getExtendsClause(),t.getImplementsClause());
                        return super.visitClass(t,v);
                    }
                    public Void visitMethod(MethodTree t,Void v) {
                        emit("M",t,t.getName(),String.join(",",t.getParameters().stream().map(p->p.getName().toString()).toList()));
                        return super.visitMethod(t,v);
                    }
                    public Void visitVariable(VariableTree t,Void v) {
                        if(t.getInitializer()!=null && t.getInitializer() instanceof MethodInvocationTree call
                           && call.getMethodSelect().toString().endsWith(".register")) {
                            var params=new ArrayList<String>();
                            if(call.getArguments().size()==2 && call.getArguments().get(1) instanceof LambdaExpressionTree lambda
                               && lambda.getBody() instanceof NewClassTree instance){
                                for(var p:instance.getArguments())params.add(p.toString());
                            }
                            emit("R",t,t.getName(),t.getType(),call.getMethodSelect(),String.join("§§",params));
                        }
                        return super.visitVariable(t,v);
                    }
                    public Void visitMethodInvocation(MethodInvocationTree t,Void v) {
                        String name=t.getMethodSelect().toString();
                        if(name.endsWith(".put") && t.getArguments().size()==2) {
                            var a=t.getArguments();
                            if(a.get(0).toString().equals("this") || name.equals("recipes.put"))
                                emit("P",t,name,a.get(0),pos.getStartPosition(unit,a.get(1)),pos.getEndPosition(unit,a.get(1)),String.join("&&",guards));
                        }
                        return super.visitMethodInvocation(t,v);
                    }
                }.scan(unit,null);
            }
        }
        out.flush();
    }
}
