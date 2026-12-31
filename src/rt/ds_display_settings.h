#pragma once
namespace ds {
// Keep in sync with DsDisplaySettings.java. Unset or invalid: preserve INI.
inline bool validDisplaySettings(int p) {
    if(p<0||p>122||(p&3)==3)return false;
    int rate=p>>2;return rate==0||(rate>=5&&rate<=30);
}
inline void applyDisplaySettings(int p,bool& split,bool& touch,int& rate){
    if(!validDisplaySettings(p))return;
    int mode=p&3;if(mode==1)split=false;else if(mode==2){split=true;touch=false;}
    if(p>>2)rate=p>>2;
}
}
