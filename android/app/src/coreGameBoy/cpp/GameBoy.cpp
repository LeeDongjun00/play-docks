#include "libretro.h"

#include <jni.h>
#include <algorithm>
#include <array>
#include <cstdint>
#include <cstring>
#include <fstream>
#include <string>
#include <vector>

namespace {
constexpr unsigned MaxWidth = 256;
constexpr unsigned MaxHeight = 224;
std::array<jint, MaxWidth * MaxHeight + 2> pixels{};
std::array<jshort, 4096> sound{};
std::vector<char> rom;
std::string biosDirectory;
size_t samples = 0;
unsigned keys = 0;
unsigned width = 0;
unsigned height = 0;
retro_pixel_format format = RETRO_PIXEL_FORMAT_RGB565;
bool initialized = false;
bool loaded = false;

bool environment(unsigned command, void* data) {
    switch (command) {
        case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY:
            *static_cast<const char**>(data) = biosDirectory.c_str();
            return true;
        case RETRO_ENVIRONMENT_GET_CAN_DUPE:
            *static_cast<bool*>(data) = true;
            return true;
        case RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE:
            *static_cast<bool*>(data) = false;
            return true;
        case RETRO_ENVIRONMENT_GET_INPUT_BITMASKS:
            return true;
        case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT:
            if (*static_cast<retro_pixel_format*>(data) != RETRO_PIXEL_FORMAT_RGB565) {
                return false;
            }
            format = RETRO_PIXEL_FORMAT_RGB565;
            return true;
        default:
            return false;
    }
}

void video(const void* data, unsigned w, unsigned h, size_t pitch) {
    if (!data || !w || !h || w > MaxWidth || h > MaxHeight ||
        format != RETRO_PIXEL_FORMAT_RGB565 || pitch < w * sizeof(uint16_t)) {
        return;
    }
    width = w;
    height = h;
    pixels[0] = static_cast<jint>(w);
    pixels[1] = static_cast<jint>(h);
    for (unsigned y = 0; y < h; ++y) {
        auto* row = reinterpret_cast<const uint16_t*>(
            static_cast<const uint8_t*>(data) + y * pitch);
        for (unsigned x = 0; x < w; ++x) {
            unsigned r = (row[x] >> 11) & 31;
            unsigned g = (row[x] >> 5) & 63;
            unsigned b = row[x] & 31;
            pixels[2 + y * w + x] = static_cast<jint>(
                0xFF000000u | ((r * 255 / 31) << 16) | ((g * 255 / 63) << 8) | (b * 255 / 31));
        }
    }
}

size_t audioBatch(const int16_t* data, size_t frames) {
    const auto count = std::min(frames, (sound.size() - samples) / 2);
    std::copy_n(data, count * 2, sound.begin() + samples);
    samples += count * 2;
    return count;
}

void audioSample(int16_t left, int16_t right) {
    const int16_t pair[] = {left, right};
    audioBatch(pair, 1);
}

void inputPoll() {}

int16_t inputState(unsigned port, unsigned device, unsigned, unsigned id) {
    if (port != 0 || device != RETRO_DEVICE_JOYPAD) return 0;
    if (id == RETRO_DEVICE_ID_JOYPAD_MASK) return static_cast<int16_t>(keys);
    return id < 16 && (keys & (1u << id)) ? 1 : 0;
}

std::string stringFromJava(JNIEnv* env, jstring input) {
    const char* value = env->GetStringUTFChars(input, nullptr);
    if (!value) return {};
    std::string result(value);
    env->ReleaseStringUTFChars(input, value);
    return result;
}

void closeCore() {
    if (loaded) retro_unload_game();
    if (initialized) retro_deinit();
    initialized = loaded = false;
    std::vector<char>().swap(rom);
    width = height = keys = 0;
    samples = 0;
}
}

extern "C" JNIEXPORT jdoubleArray JNICALL
Java_me_magnum_melonds_playdock_GameBoyNative_open(
    JNIEnv* env, jobject, jstring path, jstring bios) {
    if (initialized) return nullptr;
    const auto filename = stringFromJava(env, path);
    std::ifstream file(filename, std::ios::binary | std::ios::ate);
    const auto length = file.tellg();
    if (!file || length <= 0 || length > 32 * 1024 * 1024) return nullptr;
    rom.resize(static_cast<size_t>(length));
    file.seekg(0);
    if (!file.read(rom.data(), length)) {
        rom.clear();
        return nullptr;
    }
    biosDirectory = stringFromJava(env, bios);
    retro_set_environment(environment);
    retro_set_video_refresh(video);
    retro_set_audio_sample(audioSample);
    retro_set_audio_sample_batch(audioBatch);
    retro_set_input_poll(inputPoll);
    retro_set_input_state(inputState);
    retro_init();
    initialized = true;
    const retro_game_info game{filename.c_str(), rom.data(), rom.size(), nullptr};
    if (!retro_load_game(&game)) {
        closeCore();
        return nullptr;
    }
    loaded = true;
    retro_system_av_info info{};
    retro_get_system_av_info(&info);
    const jdouble timing[] = {info.timing.fps, info.timing.sample_rate};
    auto result = env->NewDoubleArray(2);
    if (result) env->SetDoubleArrayRegion(result, 0, 2, timing);
    else closeCore();
    return result;
}

extern "C" JNIEXPORT jint JNICALL
Java_me_magnum_melonds_playdock_GameBoyNative_frame(
    JNIEnv* env, jobject, jint mask, jintArray frame, jshortArray audio) {
    if (!loaded) return 0;
    keys = static_cast<unsigned>(mask);
    samples = 0;
    retro_run();
    const auto count = static_cast<jsize>(width * height + 2);
    if (width && env->GetArrayLength(frame) >= count) {
        env->SetIntArrayRegion(frame, 0, count, pixels.data());
    }
    const auto available = static_cast<jsize>(
        std::min(samples, static_cast<size_t>(env->GetArrayLength(audio))));
    if (available) env->SetShortArrayRegion(audio, 0, available, sound.data());
    return available;
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_me_magnum_melonds_playdock_GameBoyNative_save(JNIEnv* env, jobject, jboolean state) {
    if (!loaded) return nullptr;
    const size_t size = state ? retro_serialize_size() : retro_get_memory_size(RETRO_MEMORY_SAVE_RAM);
    if (!size || size > 8 * 1024 * 1024) return nullptr;
    std::vector<uint8_t> serialized;
    const void* data = retro_get_memory_data(RETRO_MEMORY_SAVE_RAM);
    if (state) {
        serialized.resize(size);
        if (!retro_serialize(serialized.data(), size)) return nullptr;
        data = serialized.data();
    }
    if (!data) return nullptr;
    auto result = env->NewByteArray(static_cast<jsize>(size));
    if (result) {
        env->SetByteArrayRegion(result, 0, static_cast<jsize>(size), static_cast<const jbyte*>(data));
    }
    return result;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_me_magnum_melonds_playdock_GameBoyNative_restore(
    JNIEnv* env, jobject, jboolean state, jbyteArray input) {
    if (!loaded) return JNI_FALSE;
    const auto size = env->GetArrayLength(input);
    if (size <= 0 || size > 8 * 1024 * 1024) return JNI_FALSE;
    if (state) {
        std::vector<uint8_t> data(size);
        env->GetByteArrayRegion(input, 0, size, reinterpret_cast<jbyte*>(data.data()));
        return retro_unserialize(data.data(), data.size());
    }
    void* memory = retro_get_memory_data(RETRO_MEMORY_SAVE_RAM);
    if (!memory || static_cast<size_t>(size) > retro_get_memory_size(RETRO_MEMORY_SAVE_RAM)) {
        return JNI_FALSE;
    }
    env->GetByteArrayRegion(input, 0, size, static_cast<jbyte*>(memory));
    return JNI_TRUE;
}

extern "C" JNIEXPORT void JNICALL
Java_me_magnum_melonds_playdock_GameBoyNative_close(JNIEnv*, jobject) {
    closeCore();
}
