package aethereal.render;
import java.util.function.Supplier;
public final class Fonts {
 private static final MsdfFont MEDIUM=new MsdfFont("inter-medium"), SEMIBOLD=new MsdfFont("inter-semi");
 public static final Supplier<MsdfFont> INTER_MEDIUM=()->MEDIUM, INTER_SEMIBOLD=()->SEMIBOLD;
}
