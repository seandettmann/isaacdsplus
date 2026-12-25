#pragma once
#include "ds_atlas.h"
#include <jni.h>

namespace atlas {
// Poll on the SDL thread. The generation changes whenever the presentation
// is replaced. Never send an old tap into a new display or a modal.
class AtlasDisplay {
    LowerAtlas menu;
    int generation=0;
    bool active=false;
    int exchange(int op, const uint32_t* pixels=nullptr) {
        auto* env=static_cast<JNIEnv*>(SDL_AndroidGetJNIEnv());
        if (!env) return -1;
        auto activity=static_cast<jobject>(SDL_AndroidGetActivity());
        if (!activity) return -1;
        auto cls=env->GetObjectClass(activity);
        auto method=env->GetStaticMethodID(cls,"dsAtlas","(III[I)I");
        jintArray data=nullptr;
        if (pixels && method) {
            data=env->NewIntArray(640*558);
            if (data) env->SetIntArrayRegion(data,0,640*558,reinterpret_cast<const jint*>(pixels));
        }
        int result=-1;
        if (method && !env->ExceptionCheck())
            result=env->CallStaticIntMethod(cls,method,op,generation,menu.arrow,data);
        if (env->ExceptionCheck()) { env->ExceptionClear(); result=-1; }
        if (data) env->DeleteLocalRef(data);
        env->DeleteLocalRef(cls);
        env->DeleteLocalRef(activity);
        return result;
    }
public:
    ~AtlasDisplay() { exchange(-1); }
    bool input(App& app, Input& in) {
        int tap=exchange(0);
        if (tap<0) {
            active=false;
            in.nav.erase(std::remove(in.nav.begin(),in.nav.end(),LowerAtlas::swapFocus),in.nav.end());
            if (tap==-1) { generation=0; return false; }
            generation=-tap-1;
            return true;
        }
        if (!active) return true;
        if (app.lowerBlocked()) {
            in.nav.erase(std::remove(in.nav.begin(),in.nav.end(),LowerAtlas::swapFocus),in.nav.end());
            return false;
        }
        bool changed=menu.route(app,in,tap);
        if (!menu.upper && !app.lowerBlocked()) in.pad=false;
        return changed;
    }
    void update(App& app) {
        if (!generation) return;
        if (auto px=menu.draw(app,!active)) active=exchange(1,px)>0;
    }
};
}
