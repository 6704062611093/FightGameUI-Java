import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.*;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.swing.Timer;

public class FightGameUI {
    JFrame frame;
    CardLayout cardLayout;
    JPanel mainPanel;

    FightGame gamePanel;
    JPanel menuPanel;
    JPanel gameOverPanel;

    JLabel winnerLabel;

    private JButton createImageButton(String path, int width, int height) {
        ImageIcon icon = new ImageIcon(path);
        Image scaledImg = icon.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
        ImageIcon scaledIcon = new ImageIcon(scaledImg);

        JButton btn = new JButton(scaledIcon);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        return btn;
    }


    public FightGameUI() {
        frame = new JFrame("8-Bit Fight");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(800, 500);
        frame.setResizable(false);

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

      
    // ===== Menu Panel =====
    menuPanel = new JPanel(new GridBagLayout()) {
    BufferedImage bgImage, p1Image, p2Image;
    {
        try {
            bgImage = ImageIO.read(new File("asset/menu_bg.png")); // ภาพพื้นหลังเมนู
          
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (bgImage != null) g.drawImage(bgImage, 0, 0, getWidth(), getHeight(), this);
        // วาดตัวละคร
        if (p1Image != null) g.drawImage(p1Image, 100, getHeight() - 150, 80, 100, this);
        if (p2Image != null) g.drawImage(p2Image, getWidth() - 180, getHeight() - 150, 80, 100, this);
    }
};

        menuPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.gridx = 0;
        gbc.gridy = GridBagConstraints.RELATIVE;

        // ใช้เมธอดสร้างปุ่มที่ย่อขนาดได้
        JButton map1Btn = createImageButton("asset/btn_map1.png", 200, 60);
        JButton map2Btn = createImageButton("asset/btn_map2.png", 200, 60);
        JButton outBtn  = createImageButton("asset/btn_out.png", 200, 60);

        // ใส่ action
        map1Btn.addActionListener(e -> startGame(0));
        map2Btn.addActionListener(e -> startGame(1));
        outBtn.addActionListener(e -> System.exit(0));

        // เพิ่มเข้า panel
        menuPanel.add(map1Btn, gbc);
        menuPanel.add(map2Btn, gbc);
        menuPanel.add(outBtn, gbc);



        // ===== Game Panel =====
        gamePanel = new FightGame(this);

        // ===== Game Over Panel =====
        gameOverPanel = new JPanel();
        gameOverPanel.setBackground(Color.DARK_GRAY);
        gameOverPanel.setLayout(new BorderLayout());

        winnerLabel = new JLabel("GAME OVER", SwingConstants.CENTER);
        winnerLabel.setFont(new Font("Arial", Font.BOLD, 30));
        winnerLabel.setForeground(Color.YELLOW);

        JButton restartBtn = new JButton("BACK TO MENU");
        restartBtn.addActionListener(e -> cardLayout.show(mainPanel, "Menu"));

        gameOverPanel.add(winnerLabel, BorderLayout.CENTER);
        gameOverPanel.add(restartBtn, BorderLayout.SOUTH);

        // ===== Add panels to main =====
        mainPanel.add(menuPanel, "Menu");
        mainPanel.add(gamePanel, "Game");
        mainPanel.add(gameOverPanel, "GameOver");

        frame.add(mainPanel);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        cardLayout.show(mainPanel, "Menu");
    }

    public void startGame(int mapIndex) {
        gamePanel.setMap(mapIndex);
        gamePanel.resetGame();
        cardLayout.show(mainPanel, "Game");
        gamePanel.requestFocusInWindow();
    }

    public void showGameOver(String winner) {
        winnerLabel.setText("GAME OVER - " + winner);
        cardLayout.show(mainPanel, "GameOver");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(FightGameUI::new);
    }
}
// ===================== FightGame =====================
class FightGame extends JPanel implements ActionListener, KeyListener {
    public static final int WIDTH = 800;
    public static final int HEIGHT = 450;

    javax.swing.Timer timer;
    FightGameUI ui;

    Player p1, p2;
    boolean p1Left, p1Right, p1Attack, p1Jump;
    boolean p2Left, p2Right, p2Attack, p2Jump;

    ArrayList<MapData> maps;
    int currentMap = 0;

    final int gravity = 1;
    final int groundY = HEIGHT - 90;

    boolean gameOver = false;
    BufferedImage heartImg;


    public FightGame(FightGameUI ui) {
        this.ui = ui;
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);

        p1 = new Player(100, groundY, "asset/p1_idle.png", "asset/p1_attack.png", "asset/p1_hit.png", 60, 70);
        p2 = new Player(650, groundY, "asset/p2_idle.png", "asset/p2_attack.png", "asset/p2_hit.png", 60, 70);p2.facingRight = false;

        try {
            heartImg = ImageIO.read(new File("asset/heart.png"));
        } catch (IOException e) {
            e.printStackTrace();
        }

        maps = new ArrayList<>();
        MapData map0 = new MapData("asset/map0.png", "asset/floor1.png");
        map0.addObstacle(new Rectangle(0, groundY, WIDTH, HEIGHT - groundY));
        map0.addObstacle(new Rectangle(580, groundY - 100, 120, 16));
        map0.addObstacle(new Rectangle(100, groundY - 100, 120, 16));
        map0.addObstacle(new Rectangle(350, groundY - 150, 120, 16));
        maps.add(map0);

        MapData map1 = new MapData("asset/map1.png", "asset/floor2.png");
        map1.addObstacle(new Rectangle(0, groundY, WIDTH, HEIGHT - groundY));
        maps.add(map1);

        timer = new javax.swing.Timer(16, this);
        timer.start();
    }

    public void setMap(int index) { currentMap = index; }

    public void resetGame() {
        p1.hp = 100; p2.hp = 100;
        p1.x = 100; p2.x = 650;
        gameOver = false;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if(gameOver) return;

        int speed = 5;
        // Player 1
        if(p1Left){ p1.vx=-speed; p1.facingRight=false;}
        else if(p1Right){p1.vx=speed; p1.facingRight=true;}
        else p1.vx=0;
        if(p1Jump && p1.onGround){p1.vy=-15; p1.onGround=false; p1Jump=false;}
        if(p1Attack){p1.attack(p2); p1Attack=false;}

        // Player 2
        if(p2Left){p2.vx=-speed; p2.facingRight=false;}
        else if(p2Right){p2.vx=speed; p2.facingRight=true;}
        else p2.vx=0;
        if(p2Jump && p2.onGround){p2.vy=-15; p2.onGround=false; p2Jump=false;}
        if(p2Attack){p2.attack(p1); p2Attack=false;}

        updatePlayerPhysics(p1);
        updatePlayerPhysics(p2);

        if(p1.hp<=0 || p2.hp<=0){
            gameOver = true;
            String winner = p1.hp>0?"Player 1 Wins!":"Player 2 Wins!";
            ui.showGameOver(winner);
        }

        repaint();
    }

    private void updatePlayerPhysics(Player p) {
        p.vy += gravity;
        int newX = p.x + p.vx;
        Rectangle futureHoriz = new Rectangle(newX, p.getTopY(), p.width, p.height);
        boolean collidedHoriz = false;
        for(Rectangle obs: maps.get(currentMap).obstacles){if(futureHoriz.intersects(obs)){collidedHoriz=true; break;}}
        if(!collidedHoriz) p.x=Math.max(0, Math.min(WIDTH-p.width,newX));
        else p.vx=0;

        int steps=Math.max(1, Math.abs(p.vy));
        int stepVy = p.vy>0?1:-1;
        for(int i=0;i<steps;i++){
            int testBottom=p.bottomY+stepVy;
            Rectangle testRect = new Rectangle(p.x, testBottom-p.height, p.width, p.height);
            boolean hit=false;
            for(Rectangle obs: maps.get(currentMap).obstacles){
                if(testRect.intersects(obs)){
                    hit=true;
                    if(stepVy>0 && (p.bottomY<=obs.y)){p.bottomY=obs.y; p.vy=0; p.onGround=true;}
                    else if(stepVy<0){p.bottomY=obs.y+obs.height+p.height; p.vy=0;}
                    break;
                }
            }
            if(!hit){p.bottomY=testBottom; p.onGround=false;} else break;
        }
        if(p.bottomY>groundY){p.bottomY=groundY; p.vy=0; p.onGround=true;}
        if(p.getTopY()<0){p.bottomY=p.height; p.vy=0;}
    }

    @Override
    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        MapData map = maps.get(currentMap);
        if(map.bgImage!=null) g.drawImage(map.bgImage,0,0,WIDTH,HEIGHT,null);
        else {g.setColor(new Color(20,20,40)); g.fillRect(0,0,WIDTH,HEIGHT);}
        for(Rectangle r: map.obstacles){if(map.tileImage!=null) g.drawImage(map.tileImage,r.x,r.y,r.width,r.height,this);}

        p1.draw(g,this); p2.draw(g,this);

        // --- HP bars ---
        drawHPBar(g,p1.hp,40,35,Color.BLUE,true);
        drawHPBar(g,p2.hp,WIDTH-260,35,Color.RED,false);

        // ===== HP Player 1 =====
        if (heartImg != null) {
            g.drawImage(heartImg, 20, 20, 50, 50, this); // หัวใจซ้ายบน
        }
       

        // ===== HP Player 2 =====
        if (heartImg != null) {
            g.drawImage(heartImg, getWidth() - 70, 20, 50, 50, this); // หัวใจขวาบน
        }
       
    }

    private void drawHPBar(Graphics g,int hp,int x,int y,Color c,boolean leftToRight){
        int w=200,h=20;
        g.setColor(Color.GRAY); g.fillRect(x,y,w,h);
        g.setColor(c);
        if(leftToRight) g.fillRect(x,y,(int)((hp/100.0)*w),h);
        else g.fillRect(x+(w-(int)((hp/100.0)*w)),y,(int)((hp/100.0)*w),h);
        g.setColor(Color.WHITE); g.drawRect(x,y,w,h);
    }

    @Override public void keyPressed(KeyEvent e){
        int c = e.getKeyCode();
        if(c==KeyEvent.VK_A)p1Left=true;
        if(c==KeyEvent.VK_D)p1Right=true;
        if(c==KeyEvent.VK_W)p1Jump=true;
        if(c==KeyEvent.VK_F)p1Attack=true;
        if(c==KeyEvent.VK_LEFT)p2Left=true;
        if(c==KeyEvent.VK_RIGHT)p2Right=true;
        if(c==KeyEvent.VK_UP)p2Jump=true;
        if(c==KeyEvent.VK_SHIFT)p2Attack=true;
        if(c==KeyEvent.VK_M) currentMap=(currentMap+1)%maps.size();
    }
    @Override public void keyReleased(KeyEvent e){
        int c=e.getKeyCode();
        if(c==KeyEvent.VK_A)p1Left=false;
        if(c==KeyEvent.VK_D)p1Right=false;
        if(c==KeyEvent.VK_W)p1Jump=false;
        if(c==KeyEvent.VK_LEFT)p2Left=false;
        if(c==KeyEvent.VK_RIGHT)p2Right=false;
        if(c==KeyEvent.VK_UP)p2Jump=false;
    }
    @Override public void keyTyped(KeyEvent e){}

    // ================= Player =================
   class Player {
    int x, bottomY, width, height;
    int vx = 0, vy = 0;
    int hp = 100;
    boolean onGround = true;
    boolean facingRight = true;

    BufferedImage idleImage, attackImage, hitImage, currentImage;

    // Cooldown & Stun
    long lastAttackTime = 0;
    final int attackCooldown = 500;   // ms ระหว่างโจมตี
    final int attackDuration = 200;   // ms แสดงภาพตี
    final int hitStunDuration = 400;  // ms โดนตีค้าง

    final int attackRange = 60;
    final int attackDamage = 10;
    boolean canAttack = true;
    boolean isHit = false;

    public Player(int x, int bottomY, String idleFile, String attackFile, String hitFile, int width, int height) {
        this.x = x; this.bottomY = bottomY; this.width = width; this.height = height;
        try {
            idleImage = ImageIO.read(new File(idleFile));
            attackImage = ImageIO.read(new File(attackFile));
            hitImage = ImageIO.read(new File(hitFile));
            currentImage = idleImage;
        } catch (IOException ex) { ex.printStackTrace(); }
    }

    public int getTopY() { return bottomY - height; }

    public void draw(Graphics g, Component obs) {
        if (currentImage != null) {
            Graphics2D g2 = (Graphics2D) g;
            if (!facingRight) g2.drawImage(currentImage, x + width, getTopY(), -width, height, obs);
            else g2.drawImage(currentImage, x, getTopY(), width, height, obs);
        }
    }

    public void attack(Player opponent) {
        long now = System.currentTimeMillis();
        if (!canAttack || now - lastAttackTime < attackCooldown) return;

        lastAttackTime = now;
        canAttack = false;

        // แสดงภาพโจมตี
        currentImage = attackImage;
        new Timer(attackDuration, e -> {
            currentImage = idleImage;
        }).start();

        // ตรวจสอบโดน
        int centerThis = x + width / 2;
        int centerOpp = opponent.x + opponent.width / 2;
        int dx = Math.abs(centerThis - centerOpp);
        boolean verticalOverlap = !(getTopY() > opponent.bottomY || bottomY < opponent.getTopY());

        if (dx <= attackRange && verticalOverlap && !opponent.isHit) {
            opponent.hp -= attackDamage;
            if (opponent.hp < 0) opponent.hp = 0;

            opponent.isHit = true;
            opponent.currentImage = opponent.hitImage;

            // กำหนด Stun เวลาโดนตี
            new Timer(hitStunDuration, e -> {
                opponent.currentImage = opponent.idleImage;
                opponent.isHit = false;
            }).start();
        }

        // รีเซ็ต cooldown
        new Timer(attackCooldown, e -> canAttack = true).start();
    }
}


    // ================= MapData =================
    class MapData{
        BufferedImage bgImage,tileImage;
        ArrayList<Rectangle> obstacles;

        public MapData(String bgFile,String tileFile){
            obstacles = new ArrayList<>();
            try{bgImage=ImageIO.read(new File(bgFile));}catch(IOException ex){bgImage=null;}
            try{tileImage=ImageIO.read(new File(tileFile));}catch(IOException ex){tileImage=null;}
        }

        public void addObstacle(Rectangle r){obstacles.add(r);}
    }
}
