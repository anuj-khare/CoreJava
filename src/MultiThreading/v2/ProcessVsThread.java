package MultiThreading.v2;

/*
 * ==========================================================================
 *  Topic 1.1: Process vs thread, concurrency vs parallelism
 * ==========================================================================
 *
 *  PREDICT BEFORE RUNNING (trace the code line by line, per thread):
 *    P1. Will worker-1 and worker-2 print the same PID or different PIDs?
 *    P2. What will each worker print for "local"?
 *    P3. What will sharedCounter be at the end?
 *    P4. Will worker-1 always print before worker-2?
 *    P5. How many threads will the last section list? (The program creates 2.)
 *
 *  SELF-CHECK (answer in your own words):
 *    Q1. What does a thread share with other threads in its process,
 *        and what does it keep private?
 *    Q2. On a 1-core laptop, can a program be concurrent? Parallel? Why?
 *    Q3. Why can't a server create one platform thread for each of
 *        100,000 users?
 *
 *  Answers are at the bottom of this file.
 */

public class ProcessVsThread {

    static int sharedCounter = 0;   // static field → lives on the HEAP → shared by all threads

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Process ID (PID): " + ProcessHandle.current().pid());
        System.out.println("CPU cores available: " + Runtime.getRuntime().availableProcessors());

        Runnable task = () -> {
            int localCounter = 0;   // local variable → lives on THIS thread's STACK → private
            for (int i = 0; i < 3; i++) {
                localCounter++;
                sharedCounter++;
            }
            System.out.println(Thread.currentThread().getName()
                    + " | local=" + localCounter
                    + " | pid=" + ProcessHandle.current().pid());
        };

        Thread t1 = new Thread(task, "worker-1");
        Thread t2 = new Thread(task, "worker-2");
        t1.start();
        t2.start();
        t1.join();   // wait for worker-1 to finish
        t2.join();   // wait for worker-2 to finish

        System.out.println("sharedCounter = " + sharedCounter);

        System.out.println("\nThreads alive in this JVM right now:");
        Thread.getAllStackTraces().keySet()
              .forEach(t -> System.out.println("  " + t.getName() + " (daemon=" + t.isDaemon() + ")"));
    }
}

/*
 * ==========================================================================
 *  ANSWERS
 * ==========================================================================
 *
 *  P1. SAME PID, printed by both workers. Each worker's println includes
 *      "pid=", and it matches the "Process ID" line at the top: one JVM
 *      process, three threads (main, worker-1, worker-2), one PID.
 *
 *  P2. local=3 for each worker, printed ONCE. The println is after the loop,
 *      so it runs a single time. localCounter is a local variable on each
 *      thread's own stack, so the two workers never interfere with it.
 *
 *  P3. Usually 6, but NOT guaranteed. sharedCounter++ is three steps
 *      (read, add 1, write). Two threads can both read 4 and both write 5,
 *      losing one increment: a LOST UPDATE (an atomicity problem). In theory
 *      the result can be as low as 2. You almost always see 6 because each
 *      worker finishes its 3 increments before the other starts: the race
 *      window is tiny, which is exactly why such bugs hide until production.
 *
 *  P4. No guarantee. The OS scheduler decides. worker-1 usually prints first
 *      only because its job is so small it ends before worker-2 starts.
 *
 *  P5. NOT 3, and worker-1 / worker-2 are NOT listed: join() waited for them,
 *      so they have already finished. You see "main" plus JVM helper threads
 *      such as Reference Handler, Finalizer, Signal Dispatcher,
 *      Common-Cleaner and Notification Thread (mostly daemon=true). The exact
 *      list varies by JDK. Even a "single-threaded" program is multithreaded.
 *
 *  Q1. SHARED: the heap (every object made with new, and static fields),
 *      loaded classes, open files and sockets.
 *      PRIVATE: its own stack (local variables, method parameters, the chain
 *      of method calls) and its own program counter.
 *      Consequence: locals are automatically thread-safe; heap objects that
 *      several threads can reach are where concurrency bugs come from.
 *
 *  Q2. Concurrent: YES. The OS time-slices, switching between threads every
 *      few milliseconds, so many tasks make progress (dealing with many
 *      things at once). Parallel: NO. Parallelism means executing at the same
 *      instant, which needs more than one core. Concurrency is about how a
 *      program is structured; parallelism is about how it executes.
 *
 *  Q3. Each platform thread is backed 1:1 by an OS thread and reserves about
 *      1 MB of stack: 100,000 threads is roughly 100 GB of stack reservations,
 *      plus heavy OS scheduling and context-switch costs. Servers instead use
 *      thread pools (Phase 3), non-blocking reactive I/O (Phases 6-8) or
 *      virtual threads (Phase 5, Java 21+).
 */
