package de.maxzwo.tpodsmp;
import net.kyori.adventure.text.Component;
final class SmpReport36 {
 // Native boolean controls infer their width from the entire label, not a configurable width.
 // Pad the combined label once, rather than padding both lines to 280 pixels.
 static int width(String text){return CommandBook.pixelWidth(text.replaceAll("(?i)&[0-9a-fk-or]","").replace("\n",""));}
 static int groupWidth(){
  int max=0;for(int i=0;i<Reports.LABELS.size();i++)max=Math.max(max,width(Reports.LABELS.get(i))+width(Reports.DESCRIPTIONS.get(i)));
  return max;
 }
 static int padding(String text){return Math.max(0,Math.round((groupWidth()-width(text))/4f));}
 static int inputWidth(){return Math.min(360,Math.max(240,groupWidth()+20));}
 static Component label(String text){return Style.text(text+" ".repeat(padding(text)));}
}
