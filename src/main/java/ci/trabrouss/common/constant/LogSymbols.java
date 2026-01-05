package ci.trabrouss.repertoire.common.constant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class LogSymbols {

    public static final String DEBUG = "⚙";
    public static final String INFO  = "✓";
    public static final String WARN  = "⚠";
    public static final String ERROR = "✖";

    public static final String IN  = "▶";
    public static final String OUT = "◀";

    public static final String SERVICE_IN  = "►";
    public static final String SERVICE_OUT = "◄";
}