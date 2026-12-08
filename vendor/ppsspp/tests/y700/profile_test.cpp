// SPDX-License-Identifier: GPL-2.0-or-later
// No runtime dependencies: native C++ in CI, WebAssembly locally.
#include "Core/Y700Defaults.h"

static bool Equal(const char *a, const char *b) {
	while (*a && *a == *b) { ++a; ++b; }
	return *a == *b;
}

struct SectionStub {
	struct Entry { const char *key = ""; const char *value = ""; };
	Entry entries[32];
	int size = 0;
	const char *Get(const char *key) const {
		for (int i = 0; i < size; ++i)
			if (Equal(entries[i].key, key)) return entries[i].value;
		return nullptr;
	}
	bool HasKey(const char *key) const { return Get(key) != nullptr; }
	void Set(const char *key, const char *value) {
		for (int i = 0; i < size; ++i) {
			if (Equal(entries[i].key, key)) { entries[i].value = value; return; }
		}
		if (size < 32) entries[size++] = {key, value};
	}
};
struct IniStub {
	struct Entry { const char *name = ""; SectionStub section; };
	Entry entries[8];
	int size = 0;
	SectionStub *GetOrCreateSection(const char *name) {
		for (int i = 0; i < size; ++i)
			if (Equal(entries[i].name, name)) return &entries[i].section;
		if (size >= 8) return nullptr;
		entries[size].name = name;
		return &entries[size++].section;
	}
	bool Is(const char *section, const char *key, const char *expected) {
		const char *value = GetOrCreateSection(section)->Get(key);
		return value && Equal(value, expected);
	}
};

#define CHECK(condition) do { if (!(condition)) return __LINE__; } while (false)

extern "C" int RunY700ProfileTests() {
	IniStub fresh;
	Y700Defaults::Apply(fresh);
	CHECK(fresh.Is("Graphics", "GraphicsBackend", "3"));
	CHECK(fresh.Is("Graphics", "InternalResolution", "3"));
	CHECK(fresh.Is("CPU", "CPUSpeed", "0"));
	CHECK(fresh.Is("Graphics", "SkipBufferEffects", "False"));
	CHECK(fresh.Is("Graphics", "AutoFrameSkip", "False"));
	CHECK(fresh.Is("General", "EnableCheats", "False"));

	// Existing choices (including OpenGL fallback) must survive subsequent loads.
	fresh.GetOrCreateSection("Graphics")->Set("GraphicsBackend", "0");
	fresh.GetOrCreateSection("Graphics")->Set("InternalResolution", "1");
	fresh.GetOrCreateSection("CPU")->Set("CPUSpeed", "222");
	fresh.GetOrCreateSection("Custom")->Set("Unrelated", "preserve");
	const int graphicsCount = fresh.GetOrCreateSection("Graphics")->size;
	Y700Defaults::Apply(fresh);
	Y700Defaults::Apply(fresh);
	CHECK(fresh.Is("Graphics", "GraphicsBackend", "0"));
	CHECK(fresh.Is("Graphics", "InternalResolution", "1"));
	CHECK(fresh.Is("CPU", "CPUSpeed", "222"));
	CHECK(fresh.Is("Custom", "Unrelated", "preserve"));
	CHECK(fresh.GetOrCreateSection("Graphics")->size == graphicsCount);

	// A partial INI gains defaults without replacing explicit false/zero values.
	IniStub partial;
	partial.GetOrCreateSection("Graphics")->Set("HardwareTransform", "False");
	partial.GetOrCreateSection("Graphics")->Set("InflightFrames", "1");
	partial.GetOrCreateSection("CPU")->Set("CPUSpeed", "0");
	Y700Defaults::Apply(partial);
	CHECK(partial.Is("Graphics", "HardwareTransform", "False"));
	CHECK(partial.Is("Graphics", "InflightFrames", "1"));
	CHECK(partial.Is("CPU", "CPUSpeed", "0"));
	CHECK(partial.Is("Graphics", "InternalResolution", "3"));
	return 0;
}

#if !defined(__wasm__)
int main() { return RunY700ProfileTests(); }
#endif
