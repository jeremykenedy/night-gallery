precision highp float;
varying vec2 uv;
uniform float aspect;
uniform sampler2D field;
uniform float t;
uniform float palette;
vec3 accent() {
    if (palette < .5) return vec3(.12,.95,.75);
    if (palette < 1.5) return vec3(.58,1.0,.19);
    return vec3(1.0,.46,.18);
}
vec3 aurora(vec2 p) {
    vec3 col=vec3(0.);
    vec3 tint = accent();
    col+=tint*(.15*exp(-abs(p.y-.08)*5.));
    float x=p.x+.18*sin(p.y*1.47+t*.064)+.08*sin(p.x*4.-t*.1);
    for (int j=0;j<5;j++){
        float z=float(j)/4.;
        float a=x*2.7+z*.76+t*.17;
        float b=x*5.+z*3.-t*.092;
        float bend=sin(a+1.2*sin(b))*.15;
        float base=.27+.14*z+bend+.042*cos(14.*x+t*.13+z*4.)+.07*sin(b*.72);
        float h=p.y-base;
        vec3 rib=texture2D(field,vec2((x+.016*sin(6.*x+t*.1))*.59+z*.43,h*.028+t*.013)).rgb;
        float fiber=.14+rib.r*.69+rib.b*.34;
        float flow=exp(-max(h,0.)*6.4)*smoothstep(-.036,.05,h);
        vec3 color=mix(tint,vec3(.61,.25,1.),smoothstep(.0,.35,h));
        col+=color*flow*fiber*fiber*(.285+.155*sin(a*1.1+z))*(.25+1.4*rib.g);
    }
    return col;
}

void main(){
    vec2 p=vec2((uv.x-.5)*1.55*aspect,uv.y*.91-.11);
    gl_FragColor=vec4(aurora(p)*.65,1.);
}
