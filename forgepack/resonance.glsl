// Coordinates are attached to the item's vertices. RGB of constant tints selects the family.
vec3 resonanceSurface(vec3 base, vec3 albedo, float material, vec3 p, float time) {
    if (material > 8.5) return albedo;
    if (material > 3.5) {
        bool solar = material < 6.5;
        float phase = solar ? material-4.0 : material-7.0;
        float t = time * (solar ? 4.3 : 7.5) * (1.0+.32*phase);
        float axis = dot(p,vec3(-.72,.92,.44));
        float w = axis*14.0 - t + .7*sin(p.z*14.0 + p.x*5.0 + t);
        float pulse = pow(.5+.5*cos(w),5.0);
        float vein = pow(.5+.5*sin(p.y*50.0+sin(axis*28.0+t)*4.0-t),6.0);
        float sweep = pow(.5+.5*sin(axis*4.0-t*.63),18.0);
        float bright = max(albedo.b,albedo.r);
        float mask = smoothstep(.44,.89,bright);
        vec3 sparks = solar ? vec3(1.,.32,.015) : vec3(.08,.58,1.);
        vec3 aura = solar ? vec3(1.,.045,.005) : vec3(.32,.021,1.);
        vec3 lit = max(base,albedo*(.75+.16*phase));
        lit += sparks*(pulse*.5+vein*.24+phase*.10)+aura*vein*.36;
        lit += vec3(1.,.95,.85)*sweep*.64;
        return min(mix(base+sparks*sweep*.23,lit,mask),vec3(1.));
    }
    float hot = step(1.5, material);
    float attack = step(2.5, material);
    float t = time * (1.0 + hot * 0.55 + attack * 0.5);
    float arc = dot(p,vec3(-0.49,0.83,0.27));
    float edge = smoothstep(0.52,0.84,albedo.b) * smoothstep(0.38,0.80,albedo.g);
    float bronze = smoothstep(0.24,0.50,albedo.r - albedo.b);
    float rune = smoothstep(0.23,0.46,albedo.b-albedo.r);
    float ridge = sin(arc*23.0-t*7.0 + 1.65*sin(p.x*11.0+p.z*8.0+t*3.0));
    float spine = pow(0.5+0.5*ridge,4.0);
    float glimmer = pow(0.5+0.5*sin(arc*5.0-t*3.0),24.0);
    float sparks = pow(0.5+0.5*sin(arc*89.0+t*4.0+4.0*ridge),18.0);
    vec3 tide = mix(vec3(0.15,0.03,0.91),vec3(0.01,0.95,0.91),0.50+0.48*sin(t*2.0+arc*11.0));
    tide = mix(tide,vec3(1.0,0.15,0.035),attack*(0.6+0.36*ridge));
    vec3 glow = tide*(0.43+0.37*hot+0.25*spine) + vec3(0.47,0.8,1.0)*(spine+0.37*sparks);
    vec3 result = mix(base, max(base,glow),rune);
    result += edge*(vec3(0.52,0.93,1.0)*(0.34+glimmer*0.68)+glow*0.43);
    result += bronze*vec3(1.0,0.48,0.095)*(0.23+0.38*glimmer+0.25*attack);
    result += (0.25+hot*0.3)*glimmer*(tide+0.31);
    return min(result,vec3(1.0));
}
