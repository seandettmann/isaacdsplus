#pragma once
#include "core.h"
#include "platform.h"
#include <cstdint>
#include <string>
#include <unistd.h>

namespace fl::suspend {
constexpr size_t limit = 16 * 1024 * 1024;
inline uint32_t checksum(const std::string& data) {
    uint32_t hash = 2166136261u;
    for (unsigned char c : data) hash = (hash ^ c) * 16777619u;
    return hash;
}
inline bool occupied(const std::string& path) {
    return platformFileExists(path) || platformFileExists(path + ".bak");
}
inline bool writeCopy(const std::string& path, const std::string& bytes) {
    const auto tmp = path + ".tmp";
    FILE* f = platformFopen(tmp, "wb");
    if (!f) return false;
    bool ok = fwrite(bytes.data(), 1, bytes.size(), f) == bytes.size() &&
              fflush(f) == 0 && fsync(fileno(f)) == 0;
    ok = fclose(f) == 0 && ok;
    if (ok && platformReplaceFile(tmp, path)) return true;
    platformRemove(tmp);
    return false;
}
inline bool save(const std::string& path, const std::string& data) {
    if (data.empty() || data.size() > limit || occupied(path)) return false;
    auto bytes = "dsplus 1 " + std::to_string(checksum(data)) + "\n" + data;
    if (!writeCopy(path, bytes)) return false;
    // The primary is committed. Never tell the player it is safe to keep playing.
    if (!writeCopy(path + ".bak", bytes)) logf("DS+: suspension backup unavailable\n");
    return true;
}
inline std::string read(const std::string& path, const std::string& game) {
    FILE* f = platformFopen(path, "rb");
    if (!f) return {};
    std::string bytes;
    char buf[16384];
    while (bytes.size() <= limit + 32) {
        size_t n = fread(buf, 1, sizeof buf, f);
        if (!n) break;
        bytes.append(buf, n);
    }
    bool ok = feof(f) && !ferror(f);
    fclose(f);
    if (!ok) return {};
    if (bytes.compare(0, 7, "dsplus ") == 0) {
        auto end = bytes.find('\n');
        if (end > 32) return {};
        auto header = bytes.substr(0, end);
        bytes.erase(0, end + 1);
        if (header != "dsplus 1 " + std::to_string(checksum(bytes))) return {};
    }
    // Also accept an existing upstream v1 suspension.
    if (bytes.size() > limit || bytes.find("continuum 1\ngame " + game + "\n") != 0) return {};
    return bytes;
}
inline bool consume(const std::string& path) {
    for (auto suffix : {".bak", ""}) {
        const auto file = path + suffix;
        if (platformFileExists(file) && !platformRemove(file)) return false;
    }
    return true;
}
}
