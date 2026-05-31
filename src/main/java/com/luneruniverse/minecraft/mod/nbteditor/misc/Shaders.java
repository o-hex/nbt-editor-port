package com.luneruniverse.minecraft.mod.nbteditor.misc;

import java.util.ArrayList;
import java.util.List;

import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVShaders;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVShaders.MVShaderAndLayer;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVShaders.MVShaderProgram;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVShaders.MVShaderProgramKey;

public class Shaders {

	// Shader system was completely redesigned in 1.21.11
	// These are stubs for compilation - shader functionality is disabled

	public static final List<MVShaderProgram> SHADERS = new ArrayList<>();

	public static MVShaderProgram registerShader(MVShaderProgramKey key) {
		MVShaderProgram shader = new MVShaderProgram(key);
		SHADERS.add(shader);
		// 1.21.11: shader registration stubbed out
		return shader;
	}

	// Stubbed vertex format - null in 1.21.11
	public static Object POSITION_HSV_VERTEX = null;

	public static MVShaderProgramKey POSITION_HSV_PROGRAM_KEY = new MVShaderProgramKey("position_hsv", POSITION_HSV_VERTEX);
	public static MVShaderProgram POSITION_HSV_PROGRAM = registerShader(POSITION_HSV_PROGRAM_KEY);

	// Stubbed render layer - null in 1.21.11 (shaders not available)
	public static final Object GUI_HSV = null;

	public static final MVShaderAndLayer POSITION_HSV = new MVShaderAndLayer(POSITION_HSV_PROGRAM, null);

}
