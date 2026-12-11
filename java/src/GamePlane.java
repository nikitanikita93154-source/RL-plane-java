import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonArray;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.NonBlockingReader;

import java.net.ServerSocket;
import java.net.Socket;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

import java.util.Random;

class RandomBot {

    Random random = new Random();

    String[] actions = {
        "nothing",
        "left",
        "right",
        "up"
    };

    String getAction() {
        return actions[random.nextInt(actions.length)];
    }
}

class RemoteControl{
    ServerSocket server;
    Socket client;
    BufferedReader input;
    PrintWriter output;
    RemoteControl(int port) throws Exception{
        server = new ServerSocket(port);
        client = server.accept();
        input = new BufferedReader(
                new InputStreamReader(client.getInputStream(),StandardCharsets.UTF_8)
        );
        output = new PrintWriter(
                new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8), true
        );
        
    }
    
 
    JsonObject ReceiveJson() throws Exception {
        String message = input.readLine();
        if (message == null) return null;
        return JsonParser.parseString(message).getAsJsonObject();
    }
    JsonObject planeToJson(Plane plane){
        JsonObject json = new JsonObject();

        json.addProperty("x", plane.x);
        json.addProperty("y", plane.y);
        json.addProperty("health", plane.health);
        json.addProperty("ammo", plane.ammo);

        return json;
    }   
    JsonArray bulletToJson ( Bullet[] bullets){
        JsonArray array = new JsonArray();

        for (Bullet bullet : bullets) {
            JsonObject item = new JsonObject();

        if (bullet != null) {
            item.addProperty("x", bullet.x);
            item.addProperty("y", bullet.y);
            item.addProperty("active", true);
        } else {
            item.addProperty("x", 0);
            item.addProperty("y", 0);
            item.addProperty("active", false);
        }

        array.add(item);
        }
        return array;
    }
    // на передачу
    void SendJson(Plane plane1,Plane plane2, Bullet[] bullets1, Bullet[] bullets2, Wall wall,boolean gameover, int tick)  throws Exception{
        JsonObject json = new JsonObject();
	    
        json.add("plane1", planeToJson(plane1));
        json.add("plane2", planeToJson(plane2));
        json.add("bullets1", bulletToJson(bullets1));
        json.add("bullets2", bulletToJson(bullets2));
        JsonObject wallJson = new JsonObject();
        wallJson.addProperty("x1", wall.x1);
        wallJson.addProperty("x2", wall.x2);
        wallJson.addProperty("y", wall.y);
        json.add("wall", wallJson);
        json.addProperty("isgameover", gameover);
        json.addProperty("tick", tick);
        output.println(json.toString());
    }
    void close() throws Exception{
        server.close();
        client.close();

    }
}
class Plane{
    String name;
    int ammo;
    int x;
    int y;
    int health;
    Plane(String name, int ammo, int x, int y, int health){
        this.name = name;
        this.ammo = ammo;
        this.x = x;
        this.y = y;
        this.health = health;
    }
    void printStatus(){
        System.out.println("Патроны "+ ammo + " Имя "+ name + " Координаты " + x + " " + y);
    }
    int nextFireTick;

    Bullet fire(int tick) {
        if (ammo > 0 && tick >= nextFireTick) {
            nextFireTick = tick + GameWorld.BULLET_STEP_TICKS;
            ammo--;
            return new Bullet(this.x, this.y, 10);
        }
        else{return null;}
    }
    void moveRight(){
        if(x<9){x++;}
    }
    void moveLeft(){
        if(x>0){x--;}
    }

}
class Target{
    String name;
    int health;
    int x;
    int y;
    Target(String name, int health, int x, int y){
        this.name = name;
        this.health = health;
        this.x = x;
        this.y = y;
    }
    boolean isDestroyed(){
        if(health<=0){return true;}
        else{return false;}}
    void takeDamage(int damage){
        if(health-damage>=0){health-=damage;}
        else{health=0;}
    }
    void printStatus() {
        System.out.println("Имя " + name + " Здровье " + health + " Координаты " + x + " " + y);
    }
}
class Bullet{
    int x;
    int y;
    int damage;
    Bullet(int x, int y, int damage){
        this.x= x;
        this.y= y;
        this.damage= damage;
    }
    void printStatus(){
        System.out.println("Координты " + x + " " + y + " Урон " + damage);
    }
    void moveUp(){
        y--;
    }
    void moveDown(){
        y++;
    }
    boolean hits(Target target){
        if(target.x == this.x && target.y == this.y){return true;}
        else{return false;}
    }
    boolean hitsPlane(Plane target){
        if(target.x == this.x && target.y == this.y){return true;}
        else{return false;}
    }
    boolean hitsWall(Wall wall){
        if(wall.x1<= this.x && wall.x2 >= this.x && this.y == wall.y){
            return true;
        }else{return false;}
    }
}
class Wall{
	int x1;
	int x2;
	int y;
	Wall(int x1 , int x2, int y){
		this.x1 = x1;
		this.x2 = x2;
		this.y = y;
	}
	void moveLeft(){
		x1--;
		x2--;
	}
	void moveRight(){
		x1++;
		x2++;
	}
}
class ReceiveThrd implements Runnable{
    RemoteControl remote;
    BlockingQueue<JsonObject> commands = new LinkedBlockingQueue<>();
    Thread thrd;


    ReceiveThrd(RemoteControl remote, String name){
        thrd = new Thread(this, name);
        this.remote =remote;
    }
    public void run(){
        try{
            JsonObject action;
            while((action=remote.ReceiveJson())!=null){
                commands.offer(action);
            }
            
        }
        catch(Exception exc){
            System.err.println("Ошибка соединения: " + exc.getMessage());
        } finally {
            JsonObject exit = new JsonObject();
            exit.addProperty("action", "exit");
            commands.offer(exit);
        }
    }
    public static ReceiveThrd CreateAndStart(int port, String name) throws Exception{
        RemoteControl remote = new RemoteControl(port);
        ReceiveThrd receiveThrd = new ReceiveThrd(remote, name);
        receiveThrd.thrd.start();
        return receiveThrd;
    }

    JsonObject takeJson() throws InterruptedException {
        return commands.take();
    }
    String pollString() throws InterruptedException {
        JsonObject command = commands.poll();
        return command == null ? null : command.get("action").getAsString();
    }
}
class GameWorld {
    static final int BULLET_STEP_TICKS = 10;
    private final Random random = new Random();

    Plane plane1;
    Plane plane2;

    Bullet[] bullets1;
    Bullet[] bullets2;

    Wall wall;

    int tick;
    boolean left;

    GameWorld() {
        reset();
    }

    void reset() {
        plane1 = new Plane("Первый", 10000, random.nextInt(10), 9, 10);
        plane2 = new Plane("Второй", 10000, 9, 0, 100);

        bullets1 = new Bullet[5];
        bullets2 = new Bullet[5];

        wall = new Wall(2, 4, 5);

        tick = 0;
        left = true;
    }
    

    boolean isGameOver() {
        return plane1.health <= 0 || plane2.health <= 0;
    }
    void applyAction(Plane plane, Bullet[] bullets, String action) {

        if ("left".equals(action)) {
            plane.moveLeft();

        } else if ("right".equals(action)) {
            plane.moveRight();

        } else if ("up".equals(action)) {
            for (int i = 0; i < bullets.length; i++) {
                if (bullets[i] == null) {
                    bullets[i] = plane.fire(tick);
                    break;
                }
            }
        }
    }
    void updateWall() {
        if (tick % 20 == 0) {
            if (left) {
                if (wall.x2 > 0) {
                    wall.moveLeft();
                } else {
                    left = false;
                }
            } else {
                if (wall.x1 < 9) {
                    wall.moveRight();
                } else {
                    left = true;
                }
            }
        }
    }
    void updateBullets() {
    //обработка массива патронов 1
        for (int i = 0; i < bullets1.length; i++) {
            if (bullets1[i] != null) {
                if (tick % BULLET_STEP_TICKS == 0) {
					bullets1[i].moveUp();
					//Проверка на выход за пределы поля
					if (bullets1[i].y < 0) {
                        bullets1[i] = null;
					}
					//Урон по врагу
					if (bullets1[i] != null && bullets1[i].hitsPlane(plane2)){
                    plane2.health -= 10;
                    bullets1[i] = null;
                    }
                    //Попадание в стену
                    if (bullets1[i] != null && bullets1[i].hitsWall(wall)){
                    bullets1[i] = null;
                    }   
                }
			}
        }


                     
        //обработка массива патронов 2
        for (int i = 0; i < bullets2.length; i++) {
            if (bullets2[i] != null) {
                if (tick % BULLET_STEP_TICKS == 0) {
                    bullets2[i].moveDown();
				//Проверка на выход за пределы поля
				if (bullets2[i].y > 9) {
                    bullets2[i] = null;
							}
                //Урон по врагу
				if (bullets2[i] != null && bullets2[i].hitsPlane(plane1)){
                   plane1.health -= 10;
                   bullets2[i] = null;}
				}
                //Попадание в стену
                if (bullets2[i] != null && bullets2[i].hitsWall(wall)){
                    bullets2[i] = null;
                }                        
            }
        }
    }
    void step(String action1, String action2) {

        applyAction(plane1, bullets1, action1);
        applyAction(plane2, bullets2, action2);

        updateBullets();
        updateWall();

    tick++;
    }
}
public class GamePlane {
    public static void main(String[] args) throws Exception {
        ReceiveThrd receiver = ReceiveThrd.CreateAndStart(5000, "python");
        try {
            test(receiver, new GameWorld());
        } finally {
            receiver.remote.close();
        }
    }

    static void test(ReceiveThrd receiver, GameWorld game) throws Exception {
        while (true) {
            JsonObject command = receiver.takeJson();
            String action = command.get("action").getAsString();
            if ("exit".equals(action)) break;
            if ("reset".equals(action)) {
                game.reset();
            } else if (!game.isGameOver()) {
                System.out.println(action);
                game.step("nothing", action);
            }
            receiver.remote.SendJson(game.plane1, game.plane2, game.bullets1, game.bullets2,
                    game.wall, game.isGameOver(), game.tick);
        }
    }

    static void play(GameWorld game, ReceiveThrd reciveThrd) throws Exception{
        try (Terminal terminal = TerminalBuilder.builder()
                .system(true)
                .build()) {

            Attributes original = terminal.enterRawMode();
            try {
                NonBlockingReader reader = terminal.reader();
                while (true) {
                    String action = reciveThrd.pollString();
                    if ("exit".equals(action)) break;
                    if("reset".equals(action) || game.isGameOver()){
                            game.reset();
                    }else if(!game.isGameOver()){
                            //Управление самолетами
                            String action1 = "";
                            String action2 = action;
                            int key = reader.read(10);
                            if (key == 'a') action1 = "left";
                            if (key == 'd') action1 = "right";
                            if (key == 'w') action1 = "up";
                            if (key == 'q') break;
                            game.step(action1, action2);
                    }
                    reciveThrd.remote.SendJson(game.plane1, game.plane2, game.bullets1, game.bullets2, game.wall, game.isGameOver(),game.tick);
                    printField(game.plane1,game.plane2,game.bullets1,game.bullets2, game.wall);
                }
                reciveThrd.remote.close();
            }finally {
                terminal.setAttributes(original);
            }
        }
    }
    static void selfPlay(GameWorld game, ReceiveThrd receiveThrd)throws Exception{
        while (true) {
            
            JsonObject command = receiveThrd.takeJson();
            if (command.has("action")) {
                String action = command.get("action").getAsString();

                if ("exit".equals(action)) break;

                if ("reset".equals(action)) {
                    game.reset();
                }
            }
            String action1 = command.get("action1").getAsString();
            String action2 = command.get("action2").getAsString();
                if ("exit".equals(action1)) break;
                if ("reset".equals(action1)) {
                    game.reset();
                } else if (!game.isGameOver()) {
                    game.step(action1, action2);
                }
                receiveThrd.remote.SendJson(game.plane1, game.plane2, game.bullets1, game.bullets2, game.wall, game.isGameOver(),game.tick);
        }
        receiveThrd.remote.close();

    }
    static void printField(Plane plane, Plane plane1, Bullet[] bullets,Bullet[] bullets2, Wall wall){
        int x,y;
        StringBuilder frame = new StringBuilder();


        frame.append("+------------------------------+");
        frame.append("                     Счет       ");
		frame.append("Первый: ");
        frame.append(plane.health);
		frame.append("                     Второй: ");
		frame.append(plane1.health);
        frame.append("\n");
        for(y=0;y < 10;y++){
            frame.append("|");
            for(x=0;x<10;x++) {
                boolean hasBullet = false;
                boolean hasBullet2 = false;
                for (int i = 0; i < bullets.length; i++) {
                    if (bullets[i] != null
                            && bullets[i].x == x
                            && bullets[i].y == y) {
                        hasBullet = true;
                        break;
                    }
                }
                for (int i = 0; i < bullets2.length; i++) {
                    if (bullets2[i] != null
                            && bullets2[i].x == x
                            && bullets2[i].y == y) {
                        hasBullet2 = true;
                        break;
                    }
                }
                if (x == plane.x && y == plane.y) {
                    frame.append("/A\\");
                } else if (x == plane1.x && y == plane1.y){
                    frame.append("\\V/");
                } else if (hasBullet) {
                    frame.append(" ^ ");
                } else if (hasBullet2) {
                    frame.append(" v ");
                } else if (y == wall.y && x >= wall.x1 && x <= wall.x2) {
					frame.append("---");
				}else {frame.append(" . ");}
            }
            frame.append("|\n");
        }
        frame.append("+------------------------------+\n");
        System.out.print("\033[H\033[2J");
        System.out.print(frame);
        System.out.flush();
    }
}
