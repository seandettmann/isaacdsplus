#pragma once
#include <bitset>
#include <cstdint>
#include <optional>
#include <string>
#include <string_view>

namespace isaac_ds {
// Research evidence only. These flags are not verified Steam achievement events.
// A stock save can still be imported or tampered with. Never use this ledger to
// automatically write to an account. No credentials, network calls or game writes.
constexpr size_t kSecretSlots=114;
using SecretFlags=std::bitset<kSecretSlots>;
inline size_t slotsFor(std::string_view edition) {
    return edition=="og"?65:edition=="wotl"?99:edition=="eternal"?114:0;
}
inline bool validFlags(SecretFlags bits,size_t slots) {
    return slots>0&&slots<=kSecretSlots&&(bits>>slots).none();
}
inline std::string encodeCandidates(std::string_view edition, SecretFlags bits) {
    if(!validFlags(bits,slotsFor(edition))) return {};
    return "DSCAND1\n"+std::string(edition)+"\n"+bits.to_string()+"\n";
}
inline std::optional<SecretFlags> decodeCandidates(std::string_view edition,std::string_view bytes) {
    std::string prefix="DSCAND1\n"+std::string(edition)+"\n";
    if(bytes.size()!=prefix.size()+kSecretSlots+1||bytes.substr(0,prefix.size())!=prefix||bytes.back()!='\n') return {};
    auto body=bytes.substr(prefix.size(),kSecretSlots);
    if(body.find_first_not_of("01")!=std::string_view::npos) return {};
    SecretFlags flags{std::string(body)};
    if(!validFlags(flags,slotsFor(edition))) return {};
    return flags;
}
// Only the in-memory observation needs a known mask. Missing array elements
// and null/undefined entries are not evidence that the secret was locked.
struct SecretSnapshot {
    SecretFlags known, unlocked;

    SecretSnapshot() = default;
    // A dense bitset explicitly supplies a value for every slot.
    SecretSnapshot(SecretFlags dense) : unlocked(dense) { known.set(); }
    void observe(size_t slot, bool value) {
        known.set(slot);
        unlocked.set(slot, value);
    }
};
class CandidateObserver {
    std::optional<SecretSnapshot> baseline_;
    SecretFlags candidates_, persisted_;
public:
    void begin(std::optional<SecretSnapshot> baseline,SecretFlags previous={}) {
        baseline_=baseline; candidates_=persisted_=previous;
    }
    void invalidate() { baseline_.reset(); }
    // Call only after a successful save-file replacement, using the exact flags
    // observed before serialization (after any upstream before-save hook).
    SecretFlags committed(std::optional<SecretSnapshot> flags,bool eligible) {
        SecretFlags added;
        if(flags&&baseline_&&eligible) {
            const auto wasLocked = baseline_->known & ~baseline_->unlocked;
            added = wasLocked & flags->known & flags->unlocked & ~candidates_;
            candidates_ |= added;
        }
        baseline_=flags;
        return added;
    }
    SecretFlags pending() const {return candidates_&~persisted_;}
    bool dirty() const {return candidates_!=persisted_;}
    SecretFlags candidates() const {return candidates_;}
    void persisted() {persisted_=candidates_;}
};
}
