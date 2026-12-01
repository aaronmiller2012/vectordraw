package com.vectordraw.app;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Supplier;
import com.vectordraw.core.Document;
/** Worker-to-main handoff; lifecycle and commit policy remain with the editor. */
final class GeometryJobs {
    private GeometryJobs(){}
    static void submit(Executor worker,Executor main,Supplier<Document> job,Consumer<Document> success,Consumer<Throwable> failure){
        worker.execute(()->{Document result;try{result=job.get();}catch(RuntimeException|OutOfMemoryError e){main.execute(()->failure.accept(e));return;}main.execute(()->success.accept(result));});
    }
}
