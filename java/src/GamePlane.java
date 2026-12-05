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
    
 
    // на прием
    String ReceiveJson() throws  Exception{
        String message = input.readLine();
        JsonObject json = JsonParser.parseString(message).getAsJsonObject();
        return json.get("action").getAsString();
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
            item.addProperty("health", false);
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
        wallJson.addProperty("x2", wall.x1);
        wallJson.addProperty("y", wall.x1);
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
    Bullet fire() {
        if(ammo>0){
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
    BlockingQueue<String> commands = new LinkedBlockingQueue<>();
    Thread thrd;


    ReceiveThrd(RemoteControl remote, String name){
        thrd = new Thread(this, name);
        this.remote =remote;
    }
    public void run(){
        try{
            String action;
            while((action=remote.ReceiveJson())!=null){
                commands.offer(action);
            }
            
        }
        catch(Exception exc){
        }
    }
    public static ReceiveThrd CreateAndStart(int port, String name) throws Exception{
        RemoteControl remote = new RemoteControl(5000);
        ReceiveThrd receiveThrd = new ReceiveThrd(remote, "Python");
        receiveThrd.thrd.start();
        return receiveThrd;
    }

    String pollString(){
        return commands.poll();
    }

}
class GameWorld {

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
        plane1 = new Plane("Первый", 10000, 4, 9, 100);
        plane2 = new Plane("Второй", 10000, 3, 0, 100);

        bullets1 = new Bullet[5];
        bullets2 = new Bullet[5];

        wall = new Wall(2, 4, 5);

        tick = 0;
        left = true;
    }

    boolean isGameOver() {
        return plane1.health <= 0 || plane2.health <= 0;
    }
}
public class GamePlane {
    public static void main(String[] args) throws Exception {
        try (Terminal terminal = TerminalBuilder.builder()
                .system(true)
                .build()) {

            Attributes original = terminal.enterRawMode();
            try {
                ReceiveThrd reciveThrd = ReceiveThrd.CreateAndStart(5000, "python");
                NonBlockingReader reader = terminal.reader();
                

                GameWorld game = new GameWorld();


                System.out.print("\033[2J");
                System.out.flush();
                
				boolean left = true;
                while(true){
                    reciveThrd.remote.SendJson(game.plane1, game.plane2, game.bullets1, game.bullets2, game.wall, game.isGameOver(),game.tick);
                    if (game.isGameOver()){
                        game.reset();
                    }
                    int key = reader.read(10);
                    String action = reciveThrd.pollString();
                //Управление самолетами
                    if (key == 'a') {
                        game.plane1.moveLeft();
                    } else if (key == 'd') {
                        game.plane1.moveRight();
                    } else if (key == 'q') {
                        reciveThrd.remote.close();
                        break;
                    }else  if (key == 'w'){
                        for (int i = 0; i < game.bullets1.length; i++) {
                            if (game.bullets1[i] == null) {
                                game.bullets1[i] = game.plane1.fire();
                                break;
                            }
                        }
                    }else if ("left".equals(action)){
                        game.plane2.moveLeft();
                    }else if ("right".equals(action)) {
                        game.plane2.moveRight();
                    }else  if ("up".equals(action) ){
                       for (int i = 0; i < game.bullets2.length; i++) {
                       if (game.bullets2[i] == null) {
                           game.bullets2[i] = game.plane2.fire();
                            break;
							}
						}
					}
                     //обработка массива патронов 1
                    for (int i = 0; i < game.bullets1.length; i++) {
                        if (game.bullets1[i] != null) {
                            if(game.tick%10 == 0){
								game.bullets1[i].moveUp();
								//Проверка на выход за пределы поля
								if (game.bullets1[i].y < 0) {
                                game.bullets1[i] = null;
								}
								//Урон по врагу
								if (game.bullets1[i] != null && game.bullets1[i].hitsPlane(game.plane2)){
                                game.plane2.health -= 10;
                                game.bullets1[i] = null;
                                }
                                //Попадание в стену
                                if (game.bullets1[i] != null && game.bullets1[i].hitsWall(game.wall)){
                                game.bullets1[i] = null;
                                }   
                            }
						}
                    }


                     
                    //обработка массива патронов 2
                    for (int i = 0; i < game.bullets2.length; i++) {
                        if (game.bullets2[i] != null) {
                            if(game.tick%10 == 0){
                            game.bullets2[i].moveDown();
							//Проверка на выход за пределы поля
							if (game.bullets2[i].y > 9) {
                                game.bullets2[i] = null;
								}
							//Урон по врагу
							if (game.bullets2[i] != null && game.bullets2[i].hitsPlane(game.plane1)){
                                game.plane1.health -= 10;
                                game.bullets2[i] = null;}
							}
                            //Попадание в стену
                            if (game.bullets2[i] != null && game.bullets2[i].hitsWall(game.wall)){
                                game.bullets2[i] = null;
                            }                        
                        }
                    }




					//движение стены
                    if(game.tick % 20 == 0){
                        if(left == true){
                            if (game.wall.x2 > 0){
                                game.wall.moveLeft();
                            }else{
                                left = false;
                            }
                        }else{
                            if (game.wall.x1 < 9){
                                game.wall.moveRight();
                            }else{
                                left=true;
                            }
                        }
                    }

					printField(game.plane1,game.plane2,game.bullets1,game.bullets2, game.wall);
                    
                    game.tick++;
                }
            } finally {
                terminal.setAttributes(original);
            }
        }
    }

    static void printField(Plane plane, Plane plane1, Bullet[] bullets,Bullet[] bullets2, Wall wall){
        int x,y;
        StringBuilder frame = new StringBuilder();


        frame.append("+------------------------------+");
        frame.append("                     Счет       ");
		frame.append("Первый: ");
        frame.append(plane1.health);
		frame.append("                     Второй: ");
		frame.append(plane.health);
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
                boolean hasTarget = false;

                // for (int i = 0; i < targets.length; i++) {
                //     if (targets[i] != null
                //             && !targets[i].isDestroyed()
                //             && targets[i].x == x
                //             && targets[i].y == y) {
                //         hasTarget = true;
                //         break;
                //     }
                // }
                if (x == plane.x && y == plane.y) {
                    frame.append("/A\\");
                } else if (hasTarget) {
                    frame.append("<V>");
                } else if (hasBullet) {
                    frame.append(" ^ ");
                } else if (hasBullet2) {
                    frame.append(" v ");
                } else if (x == plane1.x && y == plane1.y){
                    frame.append("\\V/");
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