precision highp float;
varying vec2 uv;
uniform float t;
uniform vec2 resolution;
uniform float palette;
uniform float scene;
uniform float brightness;
uniform sampler2D noiseTex;
uniform sampler2D field;

#define PI 3.14159265359

float ns(vec2 p) {
    return texture2D(noiseTex, p / 256.0).r;
}
float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f*f*(3.0-2.0*f);
    return ns(i+f+.5);
}
float fbm(vec2 p) {
    return texture2D(field,p*.107).r;
}
vec3 accent() {
    if (palette < .5) return vec3(.12,.95,.75);
    if (palette < 1.5) return vec3(.58,1.0,.19);
    return vec3(1.0,.46,.18);
}
vec3 stars(vec2 p) {
    vec2 grid = p*94.0;
    vec2 cell = floor(grid);
    vec2 pos = texture2D(noiseTex,(cell+.5)/256.0).gb;
    float d = length(fract(grid)-pos);
    float seed = ns(cell+71.5);
    float star = exp(-d*d*115.0)*step(.941,seed);
    star *= .68+.32*sin(t*.37+seed*235.0);
    return mix(vec3(.65,.77,1.0),vec3(1.0,.83,.62),pos.x)*star;
}
vec3 sky(vec2 p) {
    vec3 col = mix(vec3(.012,.020,.049),vec3(.002,.005,.016),
                   clamp(p.y*.75+.15,0.0,1.0));
    float haze = fbm(p*2.4+vec2(t*.0015,0.0));
    col += vec3(.045,.055,.12)*pow(haze,3.0);
    col += stars(p);
    return col;
}
uniform sampler2D terrain,curtains;
vec3 mountains(vec2 p){
    vec2 pos=vec2(p.x*resolution.y/(resolution.x*1.55)+.5,(p.y+.11)/.91);
    vec4 land=texture2D(terrain,pos);
    vec3 atmosphere=sky(p)+texture2D(curtains,pos).rgb/0.65;
    return atmosphere*(1.-land.a)+land.rgb*.5;
}
vec3 lakeScene(vec2 p) {
    float horizon=-.095;
    if (p.y>=horizon)return mountains(p);
    float depth=horizon-p.y;
    float a=texture2D(field,vec2(p.x*.68+t*.03,depth*8.+t*.036)).r-.5;
    float ripple=texture2D(field,vec2(p.x*.23-t*.02,depth*3.1+t*.08)).r-.5;
    vec2 q=vec2(p.x+a*.021,horizon+depth*.93+(a+ripple)*(.014+depth*.13));
    vec3 c=mountains(q)*vec3(.52,.70,.88);
    c*=.83+.65*a;
    c+=accent()*(.005+.13*pow(max(0.,ripple+a),4.));
    return c;
}
vec3 eclipseScene(vec2 p) {
    vec3 c = sky(p);
    vec2 center = vec2(.12+.025*sin(t*.009),.19);
    vec2 q = p-center;
    float radius = .205;
    float r = length(q);
    float angle = atan(q.y,q.x);
    float tendril = noise(vec2(cos(angle)*5.0,sin(angle)*5.+t*.135));
    float knots = noise(vec2(cos(angle)*20.,sin(angle)*20.-t*.165));
    float ray = .047+.064*pow(tendril,2.0)+.017*knots;
    float outside = max(r-radius,0.0);
    float corona = exp(-outside/max(.006,ray));
    corona *= smoothstep(radius-.002,radius+.003,r);
    vec3 warm = mix(vec3(.49,.66,1.0),accent(),.36);
    c += warm*corona*.55;
    c += vec3(.85,.90,1.0)*exp(-outside*260.0)
         *smoothstep(radius-.003,radius+.001,r)*.85;
    float occult = 1.0-smoothstep(radius-.001,radius+.001,r);
    vec3 disk = vec3(.003,.004,.009);
    disk += .004*fbm(q*33.0+1.3);
    c = mix(c,disk,occult);

    vec2 planet = p-vec2(-.32,-1.30);
    float pr = 1.19;
    float pd = length(planet);
    float atm = exp(-abs(pd-pr)*130.0);
    c += vec3(.12,.31,.54)*atm*.55;
    if(pd<pr) {
        float z = sqrt(max(.0,pr*pr-dot(planet,planet)));
        vec3 normal = normalize(vec3(planet,z));
        float sun = max(.0,dot(normal,normalize(vec3(.55,.80,.25))));
        vec3 planetMap=texture2D(field,normal.xz*.92+vec2(t*.008,1.)).rgb;
        float continents=planetMap.r;
        float clouds=planetMap.g;
        vec3 land = mix(vec3(.008,.029,.050),vec3(.046,.067,.075),
                        smoothstep(.44,.59,continents));
        land += smoothstep(.55,.72,clouds)*vec3(.21,.23,.25);
        c = land*(.08+sun*.64);
        c += pow(1.0-normal.z,4.0)*vec3(.04,.1,.24);
    }
    return c;
}
vec3 duneScene(vec2 p) {
    vec3 c=sky(p);
    vec2 moon=p-vec2(-.55,.47);
    float r=length(moon);
    c+=vec3(.46,.58,.94)*(.35*exp(-r*5.)+.58*exp(-r*17.));
    if(r<.116){
        vec3 n=vec3(moon/.116,sqrt(max(0.,1.-r*r/.013456)));
        vec3 rock=texture2D(field,n.xy*.31+vec2(n.z*.12)).rgb;
        c+=vec3(.88,.92,1.)*(.34+.61*rock.r+.41*rock.b)*smoothstep(-.28,.38,dot(n,vec3(-.61,.54,.76)));
    }
    vec3 tint=mix(accent(),vec3(.5,.60,1.),.63);
    vec3 haze=mix(tint,vec3(.98,.44,.35),.51);
    c+=haze*(.32*exp(-abs(p.y-.04)*6.));
    c+=vec3(.30,.31,.46)*smoothstep(.55,.95,texture2D(field,p*.29+vec2(t*.008,.2)).g)*.33;
    if(p.y>.21)return c;
    for(int i=6;i>=0;i--){
        float z=float(i)/6.;
        float x=p.x*(3.8-2.*z)+t*(.024+z*.11)+21.*z;
        float curve=x+.42*sin(x*1.64+z*12.);
        float height=.067-z*z*.75+.11*(.3+z)*sin(curve)+.043*cos(2.*x+z*7.);
        float depth=height-p.y;
        if(depth<-.004)continue;
        float crest=sin(curve+3.1*depth+z*4.)+.11*sin(4.*curve-depth*6.);
        float light=smoothstep(-.19,.8,crest);
        float edge=exp(-depth*12.);
        vec3 col=mix(vec3(.009,.011,.032),tint*.49,light*(.21+.79*edge));
        float sand=texture2D(field,vec2(x*.33,depth*2.+t*.038)).r;
        float ripple=sin(x*88.+depth*48.+7.*sin(x*4.+depth*4.)+sand*2.-t*.68);
        col*=.93+.055*ripple+.16*sand;
        col+=tint*pow(sand,3.)*.37*edge;
        col+=vec3(1.,.66,.38)*exp(-depth*330.)*(.087+.26*light);
        return mix(c,mix(col,haze*.33,exp(-z*5.1)*.91),smoothstep(-.003,.002,depth));
    }
    return c;
}
void main() {
    vec2 p=(uv-.5)*vec2(resolution.x/resolution.y,1.0)*1.55;
    vec3 c;
    if(scene<.5) c=lakeScene(p);
    else if(scene<1.5) c=eclipseScene(p);
    else c=duneScene(p);
    float vignette=1.0-.25*pow(length((uv-.5)*1.2),1.8);
    c*=brightness*vignette*1.45;
    c=c/(vec3(1.0)+c*.35);
    c=pow(max(c,vec3(0.0)),vec3(.87));
    c+=(ns(gl_FragCoord.xy+fract(t)*103.0)-.5)/255.0;
    gl_FragColor=vec4(c,1.0);
}
