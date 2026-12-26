package de.maxzwo.tpodsmp;

import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.filter.AbstractFilter;
import org.apache.logging.log4j.core.config.LoggerConfig;

// Only coalesce repeated 384 -> 576 heightmap warnings. Never discard an
// exception, a different size mismatch, or the first message of each interval.
final class HeightWarnings46 extends AbstractFilter {
    private static final Pattern OLD=Pattern.compile("Ignoring heightmap data for chunk \\[-?[0-9]+, ?-?[0-9]+\\], size does not match; expected: 43, got: 37");
    private static HeightWarnings46 active;
    private static LoggerConfig root;
    private final AtomicLong seen=new AtomicLong();
    @Override public Result filter(LogEvent event){
        if(event.getThrown()!=null||event.getMessage()==null||event.getLoggerName()==null||
            !event.getLoggerName().endsWith("Heightmap"))return Result.NEUTRAL;
        if(!OLD.matcher(event.getMessage().getFormattedMessage()).matches())return Result.NEUTRAL;
        return seen.getAndIncrement()==0?Result.NEUTRAL:Result.DENY;
    }
    static void start(SmpCore core){
        if(active!=null)return;
        try{
            if(LogManager.getContext(false) instanceof org.apache.logging.log4j.core.LoggerContext ctx){
                root=ctx.getConfiguration().getRootLogger();
                active=new HeightWarnings46();
                active.start();
                root.addFilter(active);
            }
        }catch(RuntimeException|LinkageError err){core.getLogger().warning("Heightmap-Zusammenfassung nicht verfügbar.");}
    }
    static void reportPeriodically(SmpCore core){
        if(active!=null)org.bukkit.Bukkit.getScheduler().runTaskTimer(core,()->report(core),12000L,12000L);
    }
    static void report(SmpCore core){
        if(active==null)return;
        long total=active.seen.getAndSet(0);
        if(total>1)core.getLogger().info("Höhenumstellung: "+(total-1)+" weitere Heightmap-Meldungen (43 statt 37) zusammengefasst.");
    }
    static void close(SmpCore core){
        if(active==null)return;
        root.removeFilter(active);
        active.stop();
        report(core);
        active=null;
        root=null;
    }
}
