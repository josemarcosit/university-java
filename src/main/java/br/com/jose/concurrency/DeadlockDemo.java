package br.com.jose.concurrency;

/**
 * DEMONSTRACAO CONTROLADA DE DEADLOCK (rode, observe, e depois LEIA o codigo
 * do metodo mainCorrigido para ver a cura).
 *
 * Duas contas (locks A e B). Thread 1 transfere A->B: pega A, depois B.
 * Thread 2 transfere B->A: pega B, depois A.
 * Se o escalonador intercalar as threads entre os dois pega-lock,
 * T1 segura A esperando B, e T2 segura B esperando A. CICLO. PARA SEMPRE.
 */
public class DeadlockDemo {

    private static final Object lockA = new Object();
    private static final Object lockB = new Object();

    public static void main(String[] args) throws InterruptedException {
        System.out.println("PID " + ProcessHandle.current().pid()
                + " — o programa vai TRAVAR em ~2s. Observe com: jcmd <pid> Thread.print");

        Thread t1 = new Thread(() -> {
            synchronized (lockA) {
                sleep(100); // aumenta a chance do interleaving fatal
                synchronized (lockB) {
                    System.out.println("T1: conseguiu os dois locks");
                }
            }
        }, "thread-transferencia-AB");

        Thread t2 = new Thread(() -> {
            synchronized (lockB) {
                sleep(100);
                synchronized (lockA) {
                    System.out.println("T2: conseguiu os dois locks");
                }
            }
        }, "thread-transferencia-BA");

        t1.start();
        t2.start();
        t1.join(); // main trava aqui junto — e e o deadlock
        t2.join();
        System.out.println("Fim (voce provavelmente nunca vera esta linha).");
    }

    /** CURA: ORDEM GLOBAL DE LOCKS. Sempre A antes de B, para todo mundo.
     *  Sem "espera circular", a condicao 4 de Coffman quebra -> sem deadlock. */
    public static void mainCorrigido() {
        Thread t1 = new Thread(() -> transferirSeguro(lockA, lockB));
        Thread t2 = new Thread(() -> transferirSeguro(lockA, lockB)); // mesma ordem!
        t1.start(); t2.start();
    }

    private static void transferirSeguro(Object primeiro, Object segundo) {
        synchronized (primeiro) {
            synchronized (segundo) {
                System.out.println(Thread.currentThread().getName() + ": ok");
            }
        }
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) { }
    }
}