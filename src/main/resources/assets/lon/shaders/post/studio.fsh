#version 330
uniform sampler2D InSampler;
uniform sampler2D DepthSampler;
layout(std140) uniform SamplerInfo { vec2 OutSize; vec2 InSize; vec2 DepthSize; };
layout(std140) uniform LonStudioConfig { vec4 Motion; vec4 Focus; };
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 p = texCoord - 0.5;
    float aspect = OutSize.x / OutSize.y;
    if ((Motion.w == 1.0 && abs(p.y) > aspect / 4.78) ||
        (Motion.w == 2.0 && max(abs(p.x)*aspect,abs(p.y)) > 0.5*min(aspect,1.0))) {
        fragColor=vec4(0,0,0,1);
        return;
    }
    float radius = 0.0;
    if (Focus.x > 0.5) {
        float center = texture(DepthSampler,vec2(0.5)).r;
        radius = 6.0*smoothstep(0.0001,0.004,abs(texture(DepthSampler,texCoord).r-center));
    }
    vec3 col=texture(InSampler,texCoord).rgb;
    if (radius>0.05 || length(Motion.xy)>0.3) {
        for (int i=0;i<12;++i) {
            float t=(float(i)+0.5)/12.0;
            float angle=float(i)*2.399963;
            vec2 offset=Motion.xy*(t-0.5)+radius*sqrt(t)*vec2(cos(angle),sin(angle));
            col+=texture(InSampler,clamp(texCoord+offset/InSize,vec2(0),vec2(1))).rgb;
        }
        col/=13.0;
    }
    if (Focus.y>0.5 && texture(DepthSampler,texCoord).r>0.999999) {
        float x=p.x*aspect, y=p.y-Focus.w/80.0, time=Focus.z;
        if (Focus.y==1.0) {
            float edge=0.18+0.07*sin(x*5.0+time*0.4)+0.03*sin(x*13.0-time*0.2);
            float glow=smoothstep(-0.05,0.0,y-edge)*exp(-max(0.0,y-edge)*9.0);
            float fold=0.66+0.23*sin(49.0*x+time)+0.11*sin(88.0*x-time*1.2);
            col+=mix(vec3(0.1,1.0,0.68),vec3(0.48,0.28,1.0),smoothstep(0.0,0.2,y-edge))*glow*fold;
        } else if (Focus.y==2.0) {
            vec2 q=vec2(x,y-0.31);
            float a=atan(q.y,q.x)+length(q)*11.0-time*0.05;
            float dust=pow(0.5+0.5*sin(a*3.0),3.0);
            col+=vec3(0.58,0.32,0.81)*(0.3+dust)*exp(-length(q)*4.0);
        } else {
            col=mix(col,vec3(1.0,0.46,0.16),0.7*exp(-abs(y)*6.0));
        }
    }
    if (Motion.z==1.0) col*=vec3(1.12,1.02,0.88);
    if (Motion.z==2.0) col*=vec3(0.88,1.02,1.12);
    if (Motion.z==3.0) col=vec3(dot(col,vec3(0.2126,0.7152,0.0722)));
    fragColor=vec4(col,1);
}
