package skyburst;

import java.util.*;
import java.util.regex.Pattern;

/** Reconcile local deaths and visible SkyBlock skill messages in either order. */
final class CombatSignals {
    private static final Pattern GAIN=Pattern.compile(
        "\\+([0-9][0-9,.]*[kKmM]?)\\s+Combat(?: XP)?\\s*\\(([^()]{1,48})\\)",
        Pattern.CASE_INSENSITIVE);
    private static final int WINDOW=900;
    private final Deque<Long> deaths=new ArrayDeque<>(),xp=new ArrayDeque<>();
    private final LinkedHashMap<UUID,Long> vanished=new LinkedHashMap<>();
    private final Map<UUID,Long> counted=new HashMap<>();
    private String last="";
    private long lastSeen;
    static boolean skyblock(String address,String title){
        String host=address.toLowerCase(Locale.ROOT).split(":",2)[0];
        return (host.equals("hypixel.net")||host.endsWith(".hypixel.net"))
            && title.replaceAll("§.","").toUpperCase(Locale.ROOT).contains("SKYBLOCK");
    }
    boolean overlay(String line,long t){
        if(line.length()>1024)return false;
        var m=GAIN.matcher(line.replaceAll("§.","").replace('\u00a0',' '));
        if(!m.find())return false;
        String value=m.group();
        boolean repeat=value.equals(last)&&t-lastSeen<1800;
        last=value;lastSeen=t;
        if(repeat)return false;
        prune(t);
        if(!deaths.isEmpty())deaths.removeFirst();
        else if(xp.size()<64)xp.addLast(t);
        return true;
    }
    void lost(UUID id,long t){
        if(!counted.containsKey(id)&&vanished.size()<64)vanished.putIfAbsent(id,t);
    }
    boolean death(UUID id,long t,boolean sky){
        prune(t);
        if(counted.putIfAbsent(id,t+30000)!=null)return false;
        vanished.remove(id);
        if(sky){
            if(!xp.isEmpty())xp.removeFirst();
            else if(deaths.size()<64)deaths.addLast(t);
        }
        return true;
    }
    void prune(long t){
        while(!deaths.isEmpty()&&t-deaths.peekFirst()>WINDOW)deaths.removeFirst();
        while(!xp.isEmpty()&&t-xp.peekFirst()>WINDOW)xp.removeFirst();
        vanished.values().removeIf(at->t-at>WINDOW);
        counted.values().removeIf(until->until<t);
    }
    int resolve(long t,boolean standalone){
        prune(t);
        int result=0;
        while(!xp.isEmpty()){
            if(!vanished.isEmpty()){
                UUID id=vanished.keySet().iterator().next();
                vanished.remove(id);
                counted.put(id,t+30000);
            }else if(!standalone||t-xp.peekFirst()<750)break;
            xp.removeFirst();result++;
        }
        return result;
    }
}
