package com.luneruniverse.minecraft.mod.nbteditor.multiversion;

import java.util.function.Consumer;
import java.util.function.Supplier;

import com.google.common.collect.ImmutableMap;

import net.minecraft.client.gl.Defines;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.RenderLayer;

public class MVShaders {

	// Shader system was completely redesigned in 1.21.11
	// These are stubs that provide minimal functionality for compilation

	public static record MVShaderProgramKey(String name, Object vertexFormat, Object mcKey) {
		public MVShaderProgramKey(String name, Object vertexFormat) {
			this(name, vertexFormat, null);
		}
	}
	public static class MVShaderProgram {
		public final MVShaderProgramKey key;
		public ShaderProgram shader;
		public MVShaderProgram(MVShaderProgramKey key) {
			this.key = key;
		}
	}
	public static record MVShaderAndLayer(MVShaderProgram shader, RenderLayer layer) {}

	// These elements are stubbed for 1.21.11
	public static final Object POSITION_ELEMENT = null;
	public static final Object TEXTURE_ELEMENT = null;
	public static final Object LIGHT_ELEMENT = null;

	public static Object createFormat(Consumer<ImmutableMap.Builder<String, Object>> builderConsumer) {
		// Stubbed for 1.21.11 - returns null
		return null;
	}

	public static Object newRenderPhaseShaderProgram(MVShaderProgram shader) {
		// Stubbed for 1.21.11 - shader rendering is not available
		return null;
	}

	public static boolean areShadersAvailable() {
		// 1.21.11: shader pipeline redesigned
		// Custom shaders would need to be reimplemented
		return false;
	}

}
