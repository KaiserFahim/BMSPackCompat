package net.bms.packcompat;
import java.util.*;
import java.util.regex.*;
import com.google.gson.*;
import org.bukkit.event.*;
import org.bukkit.plugin.java.JavaPlugin;
import dev.lone.itemsadder.api.Events.ItemsAdderPackCompressedEvent;
public final class BMSPackCompat extends JavaPlugin implements Listener {
 private static final Pattern MODERN=Pattern.compile("(?:^|.*/)assets/minecraft/items/(shield|totem_of_undying)\\.json");
 private static final Pattern LEGACY=Pattern.compile("(?:^|.*/)assets/minecraft/models/item/(shield|shield_blocking|totem_of_undying|totem)\\.json");
 public void onEnable(){getServer().getPluginManager().registerEvents(this,this);getLogger().info("Shield/totem pack compatibility enabled for ItemsAdder pack generation.");}
 public static Set<String> filter(Map<String,String> files){
  Set<String> remove=new LinkedHashSet<>(); Set<String> custom=new HashSet<>();
  for(var e:files.entrySet()) {var m=MODERN.matcher(e.getKey()); if(!m.matches())continue;
   try {var root=JsonParser.parseString(e.getValue()).getAsJsonObject();var model=root.getAsJsonObject("model");
    if(model!=null && model.has("type") && model.get("type").getAsString().replace("minecraft:","").equals("range_dispatch") && model.has("property") && model.get("property").getAsString().replace("minecraft:","").equals("custom_model_data") && model.has("entries") && model.getAsJsonArray("entries").isEmpty()) remove.add(e.getKey());
    else custom.add(m.group(1));
   }catch(RuntimeException ex){custom.add(m.group(1));}
  }
  for(var e:files.entrySet()) {var m=LEGACY.matcher(e.getKey());if(!m.matches())continue;
   String family=m.group(1).startsWith("shield")?"shield":"totem_of_undying";if(custom.contains(family))continue;
   try{var root=JsonParser.parseString(e.getValue()).getAsJsonObject();
    if(root.has("elements"))continue;
    String parent=root.has("parent")?root.get("parent").getAsString().replace("minecraft:",""):"";
    if(!Set.of("builtin/entity","item/generated","item/handheld","item/shield").contains(parent))continue;
    boolean cmd=false;
    if(root.has("overrides"))for(var o:root.getAsJsonArray("overrides")){var pred=o.getAsJsonObject().getAsJsonObject("predicate"); if(pred==null || pred.keySet().stream().anyMatch(k->!k.equals("blocking")))cmd=true;}
    if(!cmd)remove.add(e.getKey());
   }catch(RuntimeException ignored){}
  }
  remove.removeIf(path->{var m=MODERN.matcher(path);return m.matches() && custom.contains(m.group(1));});
  return remove;
 }
 @EventHandler(priority=EventPriority.HIGHEST)
 public void build(ItemsAdderPackCompressedEvent event){
  Map<String,String> files=new LinkedHashMap<>();
  for(Object k:event.getEntries().keySet()){String path=(String)k;if(!MODERN.matcher(path).matches()&&!LEGACY.matcher(path).matches())continue;
   try{files.put(path,event.getEntry(path).getText());}catch(Exception ex){getLogger().warning("Preserving unreadable pack entry: "+path);}
  }
  Set<String> removed=filter(files);for(String path:removed)event.removeEntry(path);
  getLogger().info("Pack compatibility: removed "+removed.size()+" unused vanilla shield/totem overrides; custom models retained.");
 }
}
