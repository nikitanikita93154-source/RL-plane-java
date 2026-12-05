class MyThread implements Runnable {
    String thrdName;

    MyThread(String name) {
        thrdName = name;
    }
    public void run() { 
        System.out.println(thrdName + " - load");
        try {
            for(int count = 0; count <= 10; count++){
                Thread.sleep(400);
                System.out.println(thrdName + " counter: "+ count);
            }
            
        }
        catch(InterruptedException exc){
            System.out.println("error");
        }
        System.out.println("completion");
    }
}
/**
 * MnPotok
 */
public class MnPotok {
    public static void main(String[] args) {
        System.out.println("Main thread");
        MyThread mt = new MyThread("First thead");
        Thread newThrd = new Thread(mt);

        newThrd.start();

        for(int i=0; i<50; i++){
            System.out.print(i + " ");
            try{
                Thread.sleep(100);

            }
            catch(InterruptedException exc){
                System.out.println("main error");
            }
        }
        System.out.println("end");
    }

    
}