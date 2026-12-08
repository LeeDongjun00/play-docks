// SPDX-License-Identifier: GPL-2.0-or-later
#pragma once

// Separate from the emulation core: this flavor changes initial settings only.
// Kept generic so the missing-key behavior can be tested without a GPU or ROM.
namespace Y700Defaults {
template <typename Ini>
void Apply(Ini &ini) {
	struct Setting {
		const char *section;
		const char *key;
		const char *value;
	};
	static constexpr Setting settings[] = {
		{"Graphics", "GraphicsBackend", "3"},
		{"Graphics", "InternalResolution", "3"},
		{"Graphics", "FrameSkip", "0"},
		{"Graphics", "AutoFrameSkip", "False"},
		{"Graphics", "SkipBufferEffects", "False"},
		{"Graphics", "SkipGPUReadbackMode", "0"},
		{"Graphics", "HardwareTransform", "True"},
		{"Graphics", "SoftwareSkinning", "True"},
		{"Graphics", "TextureFiltering", "1"},
		{"Graphics", "TexScalingLevel", "1"},
		{"Graphics", "ReplaceTextures", "False"},
		{"Graphics", "RenderDuplicateFrames", "False"},
		{"Graphics", "InflightFrames", "2"},
		{"Graphics", "VerticalSync", "True"},
		{"CPU", "CPUSpeed", "0"},
		{"General", "EnableCheats", "False"},
	};
	for (const auto &setting : settings) {
		auto *section = ini.GetOrCreateSection(setting.section);
		if (!section->HasKey(setting.key))
			section->Set(setting.key, setting.value);
	}
}
}  // namespace Y700Defaults
