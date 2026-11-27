package queuemate.client;

import javax.swing.*; import javax.swing.border.*; import java.awt.*;
public final class Ui { public static final Color IVORY=Color.decode("#F8F4ED"), CHARCOAL=Color.decode("#292629"), BURGUNDY=Color.decode("#874454"), TERRACOTTA=Color.decode("#D99A75"), BEIGE=Color.decode("#E8D9CE"); private Ui(){}
 public static void setup(){try{UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());}catch(Exception ignored){} UIManager.put("Label.font",new Font("Segoe UI",Font.PLAIN,14)); UIManager.put("Button.font",new Font("Segoe UI",Font.BOLD,14));}
 public static JLabel label(String text,int size,Color color){JLabel l=new JLabel(text);l.setFont(new Font("Segoe UI",Font.BOLD,size));l.setForeground(color);return l;}
 public static JPanel card(){JPanel p=new JPanel();p.setBackground(Color.WHITE);p.setBorder(new CompoundBorder(new LineBorder(BEIGE),new EmptyBorder(16,18,16,18)));return p;}
 public static JButton button(String text){JButton b=new JButton(text);b.setBackground(BURGUNDY);b.setForeground(Color.WHITE);b.setFocusPainted(false);b.setOpaque(true);b.setContentAreaFilled(true);b.setBorderPainted(false);b.setBorder(new EmptyBorder(10,18,10,18));return b;}
}
