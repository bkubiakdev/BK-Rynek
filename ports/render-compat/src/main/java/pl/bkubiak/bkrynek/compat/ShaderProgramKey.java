package pl.bkubiak.bkrynek.compat;
import net.minecraft.util.Identifier;
import com.mojang.blaze3d.vertex.VertexFormat;
public record ShaderProgramKey(Identifier id, VertexFormat format, Defines defines) {}
