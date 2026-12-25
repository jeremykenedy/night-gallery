precision highp float;
varying vec2 uv;
uniform float aspect;
uniform sampler2D field;
void main(){
    vec2 p=vec2((uv.x-.5)*1.55*aspect,uv.y*.91-.11);
    vec4 c=vec4(0.);
    for(int i=0;i<3;i++){
        float z=float(i);
        float x=p.x*(.32+z*.12)+z*.3;
        float h=texture2D(field,vec2(x,.53+z*.13)).b*.22+.095*cos(x*18.+z)-z*.101;
        vec3 crag=texture2D(field,vec2(x+p.y*.15,p.y*.41)).rgb;
        h+=crag.b*.04;
        float snow=smoothstep(.024,.19,p.y+crag.g*.18-.11)*smoothstep(.2,.88,crag.b);
        vec3 rock=mix(vec3(.031,.069,.15),vec3(.004,.013,.024),z*.49);
        rock+=vec3(.32,.47,.72)*snow*(.1+crag.r*crag.r);
        rock*=.48+.94*crag.r;
        c=mix(c,vec4(rock*2.,1.),1.-smoothstep(h-.002,h+.002,p.y));
    }
    gl_FragColor=c;
}
