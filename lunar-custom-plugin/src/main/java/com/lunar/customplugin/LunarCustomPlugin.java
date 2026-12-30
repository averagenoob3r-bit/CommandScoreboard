package com.lunar.customplugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.*;
import org.bukkit.scheduler.BukkitRunnable;
import java.io.File;
import java.io.IOException;
import java.util.*;

public final class LunarCustomPlugin extends JavaPlugin implements Listener, CommandExecutor {
    private final Map<UUID,Integer> lives = new HashMap<>();
    private final Map<UUID,Long> graceUntil = new HashMap<>();
    private final Map<UUID,UUID> pendingRevive = new HashMap<>();
    private final Map<UUID,UUID> pendingAdminTarget = new HashMap<>();
    private final Set<UUID> awaitingLifeInput = new HashSet<>();
    private final Set<UUID> ghosts = new HashSet<>();
    private NamespacedKey liveKey;
    private File dataFile;
    private YamlConfiguration data;
    private final LegacyComponentSerializer legacy = LegacyComponentSerializer.legacyAmpersand();

    @Override public void onEnable() {
        saveDefaultConfig();
        liveKey = new NamespacedKey(this,"live_item");
        dataFile = new File(getDataFolder(),"players.yml");
        loadData();
        Bukkit.getPluginManager().registerEvents(this,this);
        Objects.requireNonNull(getCommand("skipgrace")).setExecutor(this);
        Objects.requireNonNull(getCommand("withdraw")).setExecutor(this);
        Objects.requireNonNull(getCommand("revive")).setExecutor(this);
        Objects.requireNonNull(getCommand("lunaradmin")).setExecutor(this);
        Objects.requireNonNull(getCommand("setrevivespawn")).setExecutor(this);
        registerRecipe();
        for (Player p : Bukkit.getOnlinePlayers()) { applyGhostState(p); startSidebar(p); }
        new BukkitRunnable(){ public void run(){ for(Player p:Bukkit.getOnlinePlayers()){ updateSidebar(p); if(isInGrace(p)) p.sendActionBar(Component.text("Grace period: "+remainingGrace(p),NamedTextColor.AQUA)); } } }.runTaskTimer(this,20L,20L);
    }
    @Override public void onDisable(){ saveData(); for(Player p:Bukkit.getOnlinePlayers()) p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard()); }
    private void loadData(){
        if(!getDataFolder().exists()) getDataFolder().mkdirs();
        data=YamlConfiguration.loadConfiguration(dataFile);
        if(data.isConfigurationSection("players")) for(String id:data.getConfigurationSection("players").getKeys(false)){
            UUID uuid; try{uuid=UUID.fromString(id);}catch(IllegalArgumentException ex){continue;}
            lives.put(uuid,Math.max(0,data.getInt("players."+id+".lives",2)));
            long until=data.getLong("players."+id+".grace-until",0); if(until>System.currentTimeMillis()) graceUntil.put(uuid,until);
            if(data.getBoolean("players."+id+".ghost",false)) ghosts.add(uuid);
        }
    }
    private void saveData(){
        for(UUID id:new HashSet<>(lives.keySet())){ data.set("players."+id+".lives",lives.getOrDefault(id,0)); data.set("players."+id+".grace-until",graceUntil.getOrDefault(id,0L)); data.set("players."+id+".ghost",ghosts.contains(id)); }
        try{data.save(dataFile);}catch(IOException e){getLogger().severe("Could not save player lives: "+e.getMessage());}
    }
    private int getLives(UUID id){return lives.getOrDefault(id,getConfig().getInt("starting-lives",2));}
    private boolean isInGrace(Player p){return graceUntil.getOrDefault(p.getUniqueId(),0L)>System.currentTimeMillis();}
    private long remainingGrace(Player p){return Math.max(0,(graceUntil.getOrDefault(p.getUniqueId(),0L)-System.currentTimeMillis()+999)/1000);}
    private void beginGrace(Player p){graceUntil.put(p.getUniqueId(),System.currentTimeMillis()+getConfig().getLong("grace-period-seconds",900)*1000L); saveData();}
    private void setGhost(Player p){ghosts.add(p.getUniqueId()); p.setGameMode(GameMode.SPECTATOR); p.sendMessage(legacy.deserialize("&cYou have no lives remaining. You are now a ghost until revived.")); saveData();}
    private void applyGhostState(Player p){if(ghosts.contains(p.getUniqueId())||getLives(p.getUniqueId())<=0){ghosts.add(p.getUniqueId());p.setGameMode(GameMode.SPECTATOR);}}
    @EventHandler public void onJoin(PlayerJoinEvent e){Player p=e.getPlayer(); if(!lives.containsKey(p.getUniqueId())){lives.put(p.getUniqueId(),getConfig().getInt("starting-lives",2));beginGrace(p);} applyGhostState(p); startSidebar(p); updateSidebar(p);}
    @EventHandler public void onRespawn(PlayerRespawnEvent e){Player p=e.getPlayer(); if(ghosts.contains(p.getUniqueId())||getLives(p.getUniqueId())<=0){Bukkit.getScheduler().runTask(this,()->setGhost(p));}else{beginGrace(p);Bukkit.getScheduler().runTask(this,()->p.sendMessage(legacy.deserialize("&bYou have 15 minutes of PvP grace.")));}}
    @EventHandler public void onDeath(PlayerDeathEvent e){Player p=e.getEntity();int next=Math.max(0,getLives(p.getUniqueId())-1);lives.put(p.getUniqueId(),next);saveData();if(next==0)Bukkit.getScheduler().runTask(this,()->setGhost(p));else p.sendMessage(legacy.deserialize("&cYou lost a life. &fLives remaining: &e"+next));}
    @EventHandler public void onDamage(EntityDamageByEntityEvent e){if(!(e.getEntity() instanceof Player victim))return;Player attacker=null;if(e.getDamager() instanceof Player p)attacker=p;else if(e.getDamager() instanceof org.bukkit.entity.Projectile projectile && projectile.getShooter() instanceof Player p)attacker=p;if(attacker==null)return;if(isInGrace(attacker)||isInGrace(victim)){e.setCancelled(true);attacker.sendMessage(legacy.deserialize("&bPvP is blocked while either player has grace."));}}
    @EventHandler public void onUse(PlayerInteractEvent e){ItemStack item=e.getItem();if(item==null||!isLive(item))return;if(e.getAction()!=org.bukkit.event.block.Action.RIGHT_CLICK_AIR&&e.getAction()!=org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK)return;e.setCancelled(true);Player p=e.getPlayer();if(ghosts.contains(p.getUniqueId())){p.sendMessage(legacy.deserialize("&cYou are a ghost. Ask another player to revive you with /revive."));return;}int amount=item.getAmount();if(amount<=1)p.getInventory().setItem(e.getHand(),null);else item.setAmount(amount-1);lives.put(p.getUniqueId(),getLives(p.getUniqueId())+1);saveData();updateSidebar(p);p.sendMessage(legacy.deserialize("&dYou used a Live. &fLives: &d"+getLives(p.getUniqueId())));}
    private ItemStack createLive(){ItemStack item=new ItemStack(Material.TOTEM_OF_UNDYING);ItemMeta meta=item.getItemMeta();meta.displayName(Component.text("Live",TextColor.color(0xAA00FF)));meta.lore(List.of(Component.text("Right-click to gain one life",NamedTextColor.GRAY)));meta.getPersistentDataContainer().set(liveKey,PersistentDataType.BYTE,(byte)1);meta.setEnchantmentGlintOverride(true);item.setItemMeta(meta);return item;}
    private boolean isLive(ItemStack item){return item!=null&&item.getType()==Material.TOTEM_OF_UNDYING&&item.getItemMeta()!=null&&item.getItemMeta().getPersistentDataContainer().has(liveKey,PersistentDataType.BYTE);}
    private void registerRecipe(){ShapedRecipe recipe=new ShapedRecipe(new NamespacedKey(this,"crafted_live"),createLive());recipe.shape("DTD","GNG","DGD");recipe.setIngredient('D',Material.DIAMOND);recipe.setIngredient('G',Material.GOLD_INGOT);recipe.setIngredient('N',Material.NETHERITE_INGOT);recipe.setIngredient('T',Material.TOTEM_OF_UNDYING);Bukkit.addRecipe(recipe);}
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){
        if(!(sender instanceof Player p)){sender.sendMessage("Players only.");return true;}
        switch(command.getName().toLowerCase(Locale.ROOT)){
            case "skipgrace" -> {if(!isInGrace(p)){p.sendMessage(legacy.deserialize("&7You do not have an active grace period."));return true;}openSkipConfirm(p);return true;}
            case "withdraw" -> {if(args.length!=1||!args[0].equalsIgnoreCase("live")){p.sendMessage("Usage: /withdraw live");return true;}if(ghosts.contains(p.getUniqueId())||getLives(p.getUniqueId())<=0){p.sendMessage(legacy.deserialize("&cYou cannot withdraw a life as a ghost or with zero lives."));return true;}if(!p.getInventory().addItem(createLive()).isEmpty()){p.sendMessage(legacy.deserialize("&cMake room in your inventory first."));return true;}lives.put(p.getUniqueId(),getLives(p.getUniqueId())-1);saveData();updateSidebar(p);p.sendMessage(legacy.deserialize("&dOne life withdrawn as a physical Live item."));return true;}
            case "revive" -> {openReviveMenu(p);return true;}
            case "lunaradmin" -> {if(!p.hasPermission("lunar.admin")){p.sendMessage(legacy.deserialize("&cYou do not have permission."));return true;}openAdminPanel(p);return true;}
            case "setrevivespawn" -> {if(!p.hasPermission("lunar.admin")){p.sendMessage(legacy.deserialize("&cYou do not have permission."));return true;}saveReviveSpawn(p);return true;}
        }return false;
    }
    private ItemStack menuItem(Material mat,String name,String lore){ItemStack i=new ItemStack(mat);ItemMeta m=i.getItemMeta();m.displayName(legacy.deserialize(name));m.lore(List.of(legacy.deserialize(lore)));i.setItemMeta(m);return i;}
    private void openSkipConfirm(Player p){Inventory inv=Bukkit.createInventory(null,27,Component.text("Skip grace period?"));inv.setItem(11,menuItem(Material.LIME_CONCRETE,"&aConfirm skip","&7Your protection ends immediately."));inv.setItem(15,menuItem(Material.RED_CONCRETE,"&cKeep grace","&7Continue your protection."));p.openInventory(inv);}
    private void openReviveMenu(Player p){List<? extends Player> targets=Bukkit.getOnlinePlayers().stream().filter(t->ghosts.contains(t.getUniqueId())&&!t.getUniqueId().equals(p.getUniqueId())).toList();if(targets.isEmpty()){p.sendMessage(legacy.deserialize("&7There are no online ghosts to revive."));return;}Inventory inv=Bukkit.createInventory(null,Math.min(54,((targets.size()+8)/9)*9),Component.text("Choose a ghost to revive"));for(Player target:targets){ItemStack head=new ItemStack(Material.PLAYER_HEAD);org.bukkit.inventory.meta.SkullMeta meta=(org.bukkit.inventory.meta.SkullMeta)head.getItemMeta();meta.setOwningPlayer(target);meta.displayName(Component.text(target.getName(),NamedTextColor.LIGHT_PURPLE));meta.lore(List.of(Component.text("Select to review revival",NamedTextColor.GRAY)));head.setItemMeta(meta);inv.addItem(head);}p.openInventory(inv);}
    private void openReviveConfirm(Player reviver,Player target){pendingRevive.put(reviver.getUniqueId(),target.getUniqueId());Inventory inv=Bukkit.createInventory(null,27,Component.text("Confirm revival"));inv.setItem(11,menuItem(Material.RED_CONCRETE,"&cCancel","&7Do not transfer a life."));inv.setItem(13,menuItem(Material.PAPER,"&d"+target.getName(),"&7Lives before: &f0\n&7Lives after: &f1\n&7Cost: one Live item"));inv.setItem(15,menuItem(Material.LIME_CONCRETE,"&aRevive","&7Consume one Live item from your inventory."));reviver.openInventory(inv);}
    @EventHandler public void onClick(InventoryClickEvent e){if(!(e.getWhoClicked() instanceof Player p))return;String title=plain(e.getView().title());if(title.equals("Skip grace period?")){e.setCancelled(true);if(e.getRawSlot()==11){graceUntil.remove(p.getUniqueId());saveData();p.closeInventory();p.sendMessage(legacy.deserialize("&eYour grace period has been skipped."));}else if(e.getRawSlot()==15)p.closeInventory();return;}if(title.equals("Choose a ghost to revive")){e.setCancelled(true);ItemStack clicked=e.getCurrentItem();if(clicked==null||clicked.getType()!=Material.PLAYER_HEAD)return;String name=plain(clicked.getItemMeta().displayName());Player target=Bukkit.getPlayerExact(name);if(target!=null&&ghosts.contains(target.getUniqueId()))openReviveConfirm(p,target);return;}if(title.equals("Lunar Admin Panel")){e.setCancelled(true);if(e.getRawSlot()==10)openAdminPlayers(p,"Admin: set player lives");else if(e.getRawSlot()==13)openAdminPlayers(p,"Admin: force revive");else if(e.getRawSlot()==16){saveReviveSpawn(p);p.closeInventory();}return;}if(title.equals("Admin: set player lives")||title.equals("Admin: force revive")){e.setCancelled(true);ItemStack clicked=e.getCurrentItem();if(clicked==null||clicked.getType()!=Material.PLAYER_HEAD)return;String name=plain(clicked.getItemMeta().displayName());Player target=Bukkit.getPlayerExact(name);if(target==null)return;if(title.equals("Admin: set player lives"))openAdminTarget(p,target);else{forceRevive(target);p.closeInventory();p.sendMessage(legacy.deserialize("&aForce revived "+target.getName()+"."));}return;}if(title.startsWith("Manage: ")){e.setCancelled(true);UUID targetId=pendingAdminTarget.get(p.getUniqueId());Player target=targetId==null?null:Bukkit.getPlayer(targetId);if(target==null){p.closeInventory();p.sendMessage(legacy.deserialize("&cTarget is no longer online."));return;}int slot=e.getRawSlot();if(slot==10){awaitingLifeInput.add(p.getUniqueId());p.closeInventory();p.sendMessage(legacy.deserialize("&eType the exact life count in chat. Type a whole number from 0 to 1000000."));}else if(slot==12||slot==13||slot==14||slot==15){int amount=slot==12?0:slot==13?1:slot==14?2:5;setLivesAdmin(target,amount);p.closeInventory();p.sendMessage(legacy.deserialize("&aSet "+target.getName()+"'s lives to "+amount+"."));}else if(slot==16){forceRevive(target);p.closeInventory();p.sendMessage(legacy.deserialize("&aForce revived "+target.getName()+"."));}return;}if(title.equals("Confirm revival")){e.setCancelled(true);if(e.getRawSlot()==11){pendingRevive.remove(p.getUniqueId());p.closeInventory();return;}if(e.getRawSlot()==15){UUID id=pendingRevive.remove(p.getUniqueId());Player target=id==null?null:Bukkit.getPlayer(id);if(target==null||!ghosts.contains(target.getUniqueId())){p.closeInventory();p.sendMessage(legacy.deserialize("&cThat player is no longer eligible for revival."));return;}int slot=findLive(p);if(slot<0){p.sendMessage(legacy.deserialize("&cYou need one crafted or withdrawn Live item."));return;}ItemStack stack=p.getInventory().getItem(slot);if(stack.getAmount()==1)p.getInventory().setItem(slot,null);else stack.setAmount(stack.getAmount()-1);lives.put(target.getUniqueId(),1);ghosts.remove(target.getUniqueId());saveData();p.closeInventory();target.setGameMode(GameMode.SURVIVAL);target.setHealth(Math.max(1.0,target.getHealth()));target.setFoodLevel(20);beginGrace(target);Location reviveSpawn=getConfig().getLocation("revive-spawn");if(reviveSpawn!=null&&reviveSpawn.getWorld()!=null)target.teleport(reviveSpawn);updateSidebar(target);p.sendMessage(legacy.deserialize("&aYou revived &d"+target.getName()+"&a. Their lives: 0 → 1."));target.sendMessage(legacy.deserialize("&dYou have been revived! &fYou now have 1 life and grace protection."));}}
    }
    private void openAdminPanel(Player p){
        Inventory inv=Bukkit.createInventory(null,27,Component.text("Lunar Admin Panel"));
        inv.setItem(10,menuItem(Material.PLAYER_HEAD,"&dManage player lives","&7Choose a player and set their lives."));
        inv.setItem(13,menuItem(Material.TOTEM_OF_UNDYING,"&aForce revive player","&7Revive any online player."));
        inv.setItem(16,menuItem(Material.BEACON,"&bSet revive spawn","&7Save your current location."));
        p.openInventory(inv);
    }
    private void openAdminPlayers(Player p,String title){
        List<? extends Player> targets=Bukkit.getOnlinePlayers().stream().sorted(Comparator.comparing(Player::getName,String.CASE_INSENSITIVE_ORDER)).toList();
        if(targets.isEmpty()){p.sendMessage(legacy.deserialize("&7No online players found."));return;}
        Inventory inv=Bukkit.createInventory(null,Math.min(54,Math.max(9,((targets.size()+8)/9)*9)),Component.text(title));
        for(Player target:targets){
            ItemStack head=new ItemStack(Material.PLAYER_HEAD);
            org.bukkit.inventory.meta.SkullMeta meta=(org.bukkit.inventory.meta.SkullMeta)head.getItemMeta();
            meta.setOwningPlayer(target);meta.displayName(Component.text(target.getName(),NamedTextColor.LIGHT_PURPLE));
            meta.lore(List.of(Component.text("Lives: "+getLives(target.getUniqueId()),NamedTextColor.GRAY)));
            head.setItemMeta(meta);inv.addItem(head);
        }
        p.openInventory(inv);
    }
    private void openAdminTarget(Player admin,Player target){
        pendingAdminTarget.put(admin.getUniqueId(),target.getUniqueId());
        Inventory inv=Bukkit.createInventory(null,27,Component.text("Manage: "+target.getName()));
        inv.setItem(10,menuItem(Material.PAPER,"&eSet exact lives","&7Enter a number in chat."));
        inv.setItem(12,menuItem(Material.RED_CONCRETE,"&cSet to 0","&7Make this player a ghost."));
        inv.setItem(13,menuItem(Material.YELLOW_CONCRETE,"&eSet to 1","&7Set exactly one life."));
        inv.setItem(14,menuItem(Material.LIME_CONCRETE,"&aSet to 2","&7Set exactly two lives."));
        inv.setItem(15,menuItem(Material.EMERALD,"&aSet to 5","&7Set exactly five lives."));
        inv.setItem(16,menuItem(Material.TOTEM_OF_UNDYING,"&dForce revive","&7Restore survival and send to revive spawn."));
        admin.openInventory(inv);
    }
    private void setLivesAdmin(Player target,int amount){
        int value=Math.max(0,amount);lives.put(target.getUniqueId(),value);
        if(value<=0){ghosts.add(target.getUniqueId());target.setGameMode(GameMode.SPECTATOR);}
        else {ghosts.remove(target.getUniqueId());if(target.getGameMode()==GameMode.SPECTATOR)target.setGameMode(GameMode.SURVIVAL);}
        saveData();updateSidebar(target);target.sendMessage(legacy.deserialize("&dAn administrator set your lives to &f"+value+"&d."));
    }
    private void forceRevive(Player target){
        lives.put(target.getUniqueId(),Math.max(1,getLives(target.getUniqueId())));
        if(getLives(target.getUniqueId())<=0)lives.put(target.getUniqueId(),1);
        ghosts.remove(target.getUniqueId());target.setGameMode(GameMode.SURVIVAL);
        target.setHealth(target.getMaxHealth());target.setFoodLevel(20);beginGrace(target);
        Location spawn=getConfig().getLocation("revive-spawn");
        if(spawn!=null&&spawn.getWorld()!=null)target.teleport(spawn);
        updateSidebar(target);saveData();
        target.sendMessage(legacy.deserialize("&aAn administrator revived you. You have &d"+getLives(target.getUniqueId())+"&a life(s) and grace protection."));
    }
    private void saveReviveSpawn(Player p){
        getConfig().set("revive-spawn",p.getLocation());saveConfig();
        p.sendMessage(legacy.deserialize("&aRevive spawn saved at your current location."));
    }
    @EventHandler public void onAdminChat(AsyncPlayerChatEvent e){
        UUID id=e.getPlayer().getUniqueId();if(!awaitingLifeInput.remove(id))return;
        e.setCancelled(true);String input=e.getMessage().trim();
        Bukkit.getScheduler().runTask(this,()->{
            Player admin=Bukkit.getPlayer(id);UUID targetId=pendingAdminTarget.get(id);Player target=targetId==null?null:Bukkit.getPlayer(targetId);
            if(admin==null)return;
            try{int amount=Integer.parseInt(input);if(amount<0||amount>1000000)throw new NumberFormatException();if(target==null){admin.sendMessage(legacy.deserialize("&cTarget is no longer online."));return;}setLivesAdmin(target,amount);admin.sendMessage(legacy.deserialize("&aSet "+target.getName()+"'s lives to "+amount+"."));}
            catch(NumberFormatException ex){admin.sendMessage(legacy.deserialize("&cEnter a whole number from 0 to 1000000."));}
        });
    }
    private int findLive(Player p){for(int i=0;i<p.getInventory().getSize();i++)if(isLive(p.getInventory().getItem(i)))return i;return -1;}
    @EventHandler public void onClose(InventoryCloseEvent e){if(e.getPlayer() instanceof Player p){String t=plain(e.getView().title());if(t.equals("Confirm revival"))pendingRevive.remove(p.getUniqueId());}}
    private String plain(Component c){return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(c);}
    private void startSidebar(Player p){Scoreboard board=Bukkit.getScoreboardManager().getNewScoreboard();Objective obj=board.registerNewObjective("lunar_lives","dummy",legacy.deserialize(getConfig().getString("scoreboard-title","&5&lLUNAR LIVES")));obj.setDisplaySlot(DisplaySlot.SIDEBAR);p.setScoreboard(board);}
    private void updateSidebar(Player p){Scoreboard board=p.getScoreboard();Objective obj=board.getObjective("lunar_lives");if(obj==null){startSidebar(p);board=p.getScoreboard();obj=board.getObjective("lunar_lives");}for(String entry:board.getEntries())board.resetScores(entry);String line=ChatColor.RED+"●"+ChatColor.WHITE+"Lives:";obj.getScore(line).setScore(2);String value=ChatColor.WHITE+String.valueOf(getLives(p.getUniqueId()));obj.getScore(value).setScore(1);}
}