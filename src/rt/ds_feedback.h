#pragma once
#include <atomic>
#include <cmath>
#include <algorithm>
#include <string>
namespace isaac_ds {
// Single game-logic producer, render-thread consumer. No account or save data.
enum class SaveWarning { None, Failed, Blocked };
class Feedback {
    std::atomic<SaveWarning> warning_{SaveWarning::None};
    std::atomic<unsigned> count_{0};
public:
    void failed(bool blocked=false) {
        if(blocked) warning_.store(SaveWarning::Blocked);
        else if(warning_.load()!=SaveWarning::Blocked) warning_.store(SaveWarning::Failed);
    }
    void committed() { if(warning_.load()!=SaveWarning::Blocked) warning_.store(SaveWarning::None); }
    SaveWarning warning() const { return warning_.load(); }
    void publish(unsigned n) {
        auto old=count_.load();
        while(!count_.compare_exchange_weak(old,old+std::min(n,114u-old))) {}
    }
    unsigned take() {return count_.exchange(0);}
};
inline Feedback feedback;
// A batch is consumed on an active secondary-render attempt; best-effort UI.
// Keep a bounded display interval, merging arrivals rather than spamming.
class Notice {
    unsigned count_=0; double end_=0;
public:
    void add(unsigned n,double now) {
        if(!std::isfinite(now)||!n)return;
        if(now>=end_)count_=0;
        count_+=std::min(n,114u-count_);end_=now+4;
    }
    std::string text(double now) const {
        if(!std::isfinite(now)||now>=end_||!count_)return {};
        return count_==1?"LOCAL SECRET SAVED":std::to_string(count_)+" LOCAL SECRETS SAVED";
    }
};
}
