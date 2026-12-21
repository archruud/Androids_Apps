import javax.tools.*;
import com.sun.source.util.JavacTask;
import java.net.URLClassLoader;
import java.nio.file.*;
import java.util.*;
public class RunTests {
    public static void main(String[] args)throws Exception{
        Path base=Path.of(args[0]),src=base.resolve("app/src/main/java/org/archruud/screenrecords"),out=Files.createTempDirectory("screenrecords-");
        JavaCompiler c=ToolProvider.getSystemJavaCompiler();
        try{
            try(StandardJavaFileManager fm=c.getStandardFileManager(null,null,null);var files=Files.list(src)){
                DiagnosticCollector<JavaFileObject> diagnostics=new DiagnosticCollector<>();
                JavacTask task=(JavacTask)c.getTask(null,fm,diagnostics,List.of("-source","17","-target","17","-proc:none"),null,
                    fm.getJavaFileObjectsFromPaths(files.filter(p->p.toString().endsWith(".java")).toList()));
                task.parse();
                for(var d:diagnostics.getDiagnostics())if(d.getKind()==Diagnostic.Kind.ERROR)throw new AssertionError(d.toString());
                System.out.println("PASS: all Java source syntax (not Android API type checking)");
            }
            int result=c.run(null,System.out,System.err,"-source","17","-target","17","-d",out.toString(),
                src.resolve("RecordingRules.java").toString(),base.resolve("tests/RecordingRulesTest.java").toString());
            if(result!=0)throw new AssertionError("compile failed");
            try(URLClassLoader loader=new URLClassLoader(new java.net.URL[]{out.toUri().toURL()})){
                loader.loadClass("org.archruud.screenrecords.RecordingRulesTest").getMethod("main",String[].class).invoke(null,(Object)new String[0]);
            }
        }finally{try(var paths=Files.walk(out)){for(Path p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
    }
}
