/* Иллюстрации блюд: рисуем тарелку сверху по описанию рецепта (посуда | основа | ингредиенты | посыпка). */
(function(){
const INK='#2B1B55';
function hash(s){let h=2166136261;for(let i=0;i<s.length;i++){h^=s.charCodeAt(i);h=Math.imul(h,16777619);}return h>>>0;}
function rng(seed){let a=seed>>>0;return()=>{a|=0;a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296;};}
const f=n=>Math.round(n*10)/10;
const pick=(r,a)=>a[Math.floor(r()*a.length)];

/* ---------- примитивы ---------- */
const P={
 grain:(x,y,s,a,c)=>`<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(s*1.15)}" ry="${f(s*.5)}" fill="${c[0]}" transform="rotate(${f(a)} ${f(x)} ${f(y)})"/>`,
 dot:(x,y,s,a,c,r)=>`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s*(.75+r()*.5))}" fill="${pick(r,c)}"/>`,
 speck:(x,y,s,a,c,r)=>`<rect x="${f(x)}" y="${f(y)}" width="${f(s*(.6+r()*.8))}" height="${f(s*.55)}" rx="${f(s*.25)}" fill="${pick(r,c)}" transform="rotate(${f(a)} ${f(x)} ${f(y)})"/>`,
 disc:(x,y,s,a,c)=>`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="${c[1]}"/><circle cx="${f(x)}" cy="${f(y)}" r="${f(s*.78)}" fill="${c[0]}"/>${c[2]?[0,1,2].map(i=>{const t=a/57+i*2.1;return`<circle cx="${f(x+Math.cos(t)*s*.35)}" cy="${f(y+Math.sin(t)*s*.35)}" r="${f(s*.1)}" fill="${c[2]}"/>`}).join(''):''}`,
 tomato:(x,y,s,a,c)=>`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="#D8392F"/><circle cx="${f(x)}" cy="${f(y)}" r="${f(s*.72)}" fill="#EE6A55"/>${[0,1,2,3].map(i=>{const t=a/57+i*1.57;return`<ellipse cx="${f(x+Math.cos(t)*s*.38)}" cy="${f(y+Math.sin(t)*s*.38)}" rx="${f(s*.2)}" ry="${f(s*.12)}" fill="#F9C9A8" transform="rotate(${f(t*57)} ${f(x+Math.cos(t)*s*.38)} ${f(y+Math.sin(t)*s*.38)})"/>`}).join('')}`,
 cherry:(x,y,s,a,c)=>`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="#D42F2A"/><circle cx="${f(x-s*.15)}" cy="${f(y-s*.1)}" r="${f(s*.62)}" fill="#F0705C"/><circle cx="${f(x-s*.3)}" cy="${f(y-s*.3)}" r="${f(s*.14)}" fill="#FFD8C8"/>`,
 strip:(x,y,s,a,c,r)=>`<rect x="${f(x-s*1.3)}" y="${f(y-s*.32)}" width="${f(s*2.6)}" height="${f(s*.64)}" rx="${f(s*.3)}" fill="${pick(r,c)}" transform="rotate(${f(a)} ${f(x)} ${f(y)})"/>`,
 cube:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><rect x="${f(x-s)}" y="${f(y-s)}" width="${f(s*2)}" height="${f(s*2)}" rx="${f(s*.35)}" fill="${c[1]||c[0]}"/><rect x="${f(x-s)}" y="${f(y-s)}" width="${f(s*1.7)}" height="${f(s*1.7)}" rx="${f(s*.35)}" fill="${c[0]}"/></g>`,
 leaf:(x,y,s,a,c,r)=>{const col=pick(r,c);return`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s*1.6)} ${f(y)} Q${f(x)} ${f(y-s*1.25)} ${f(x+s*1.6)} ${f(y)} Q${f(x)} ${f(y+s*1.25)} ${f(x-s*1.6)} ${f(y)}Z" fill="${col}"/><path d="M${f(x-s*1.3)} ${f(y)} L${f(x+s*1.3)} ${f(y)}" stroke="rgba(255,255,255,.35)" stroke-width="${f(s*.14)}"/></g>`},
 floret:(x,y,s,a,c)=>{let o=`<rect x="${f(x-s*.22)}" y="${f(y)}" width="${f(s*.44)}" height="${f(s*1.1)}" rx="${f(s*.2)}" fill="${c[2]}" transform="rotate(${f(a)} ${f(x)} ${f(y)})"/>`;for(let i=0;i<6;i++){const t=i*1.05+a/57;o+=`<circle cx="${f(x+Math.cos(t)*s*.5)}" cy="${f(y+Math.sin(t)*s*.5-s*.15)}" r="${f(s*.55)}" fill="${i%2?c[0]:c[1]}"/>`;}return o+`<circle cx="${f(x)}" cy="${f(y-s*.15)}" r="${f(s*.5)}" fill="${c[1]}"/>`;},
 slice:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><rect x="${f(x-s*1.3)}" y="${f(y-s*.75)}" width="${f(s*2.6)}" height="${f(s*1.5)}" rx="${f(s*.6)}" fill="${c[0]}"/><path d="M${f(x-s*.6)} ${f(y-s*.7)}l${f(s*.35)} ${f(s*1.4)}M${f(x+s*.15)} ${f(y-s*.7)}l${f(s*.35)} ${f(s*1.4)}" stroke="${c[1]}" stroke-width="${f(s*.22)}" stroke-linecap="round"/></g>`,
 chunk:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s)} ${f(y-s*.5)} Q${f(x-s*.3)} ${f(y-s*1.2)} ${f(x+s*.8)} ${f(y-s*.7)} Q${f(x+s*1.3)} ${f(y+s*.2)} ${f(x+s*.4)} ${f(y+s*.9)} Q${f(x-s*.8)} ${f(y+s)} ${f(x-s)} ${f(y-s*.5)}Z" fill="${c[0]}"/><ellipse cx="${f(x-s*.2)}" cy="${f(y-s*.25)}" rx="${f(s*.4)}" ry="${f(s*.2)}" fill="${c[1]}"/></g>`,
 ball:(x,y,s,a,c)=>`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="${c[1]||c[0]}"/><circle cx="${f(x-s*.1)}" cy="${f(y-s*.1)}" r="${f(s*.85)}" fill="${c[0]}"/><circle cx="${f(x-s*.35)}" cy="${f(y-s*.35)}" r="${f(s*.22)}" fill="rgba(255,255,255,.35)"/>`,
 patty:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(s*1.6)}" ry="${f(s*1.1)}" fill="${c[1]}"/><ellipse cx="${f(x-s*.1)}" cy="${f(y-s*.08)}" rx="${f(s*1.45)}" ry="${f(s*.95)}" fill="${c[0]}"/><ellipse cx="${f(x-s*.5)}" cy="${f(y-s*.35)}" rx="${f(s*.5)}" ry="${f(s*.22)}" fill="rgba(255,255,255,.22)"/></g>`,
 fillet:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><rect x="${f(x-s*1.9)}" y="${f(y-s)}" width="${f(s*3.8)}" height="${f(s*2)}" rx="${f(s*.8)}" fill="${c[0]}"/>${[-1,-.3,.4,1.1].map(k=>`<path d="M${f(x+k*s)} ${f(y-s*.85)} q${f(s*.45)} ${f(s*.85)} 0 ${f(s*1.7)}" fill="none" stroke="${c[1]}" stroke-width="${f(s*.16)}" stroke-linecap="round"/>`).join('')}</g>`,
 flake:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s*1.5)} ${f(y)} Q${f(x-s*1.2)} ${f(y-s*1.1)} ${f(x+s*.2)} ${f(y-s*.9)} Q${f(x+s*1.7)} ${f(y-s*.5)} ${f(x+s*1.3)} ${f(y+s*.6)} Q${f(x)} ${f(y+s*1.2)} ${f(x-s*1.5)} ${f(y)}Z" fill="${c[0]}"/><path d="M${f(x-s*.6)} ${f(y-s*.6)} q${f(s*.3)} ${f(s*.6)} 0 ${f(s*1.1)}M${f(x+s*.3)} ${f(y-s*.6)} q${f(s*.3)} ${f(s*.6)} 0 ${f(s*1.1)}" fill="none" stroke="${c[1]}" stroke-width="${f(s*.14)}"/></g>`,
 shrimp:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s)} ${f(y)} A${f(s)} ${f(s)} 0 1 1 ${f(x+s*.2)} ${f(y+s*.95)}" fill="none" stroke="${c[0]}" stroke-width="${f(s*.75)}" stroke-linecap="round"/><path d="M${f(x-s*.4)} ${f(y-s*.75)}l${f(s*.25)} ${f(s*.4)}M${f(x+s*.3)} ${f(y-s*.85)}l${f(-s*.1)} ${f(s*.45)}M${f(x+s*.9)} ${f(y-s*.2)}l${f(-s*.4)} ${f(s*.2)}" stroke="${c[1]}" stroke-width="${f(s*.14)}"/></g>`,
 egghalf:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(s*1.5)}" ry="${f(s*1.1)}" fill="#FFFDF6" stroke="#EDE3CF" stroke-width="${f(s*.1)}"/><circle cx="${f(x)}" cy="${f(y)}" r="${f(s*.62)}" fill="${c[0]||'#F7B528'}"/></g>`,
 friedegg:(x,y,s,a,c,r)=>{let d='';for(let i=0;i<9;i++){const t=i/9*6.283,rr=s*(1.45+r()*.4);d+=(i?'L':'M')+f(x+Math.cos(t)*rr)+' '+f(y+Math.sin(t)*rr);}return`<path d="${d}Z" fill="#FFFDF6" stroke="#EDE3CF" stroke-width="${f(s*.08)}" stroke-linejoin="round"/><circle cx="${f(x+s*.1)}" cy="${f(y)}" r="${f(s*.62)}" fill="#F7AE1E"/><circle cx="${f(x-s*.1)}" cy="${f(y-s*.18)}" r="${f(s*.18)}" fill="#FFE08A"/>`;},
 avo:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})">${[-1.5,-.5,.5,1.5].map(k=>`<path d="M${f(x+k*s*.55-s*.3)} ${f(y-s*1.5)} q${f(s*1.1)} ${f(s*1.5)} 0 ${f(s*3)} q${f(s*.55)} ${f(-s*1.5)} 0 ${f(-s*3)}Z" fill="#C9DE7E" stroke="#4E7A2B" stroke-width="${f(s*.22)}"/>`).join('')}</g>`,
 kernel:(x,y,s,a,c)=>`<rect x="${f(x-s*.6)}" y="${f(y-s*.55)}" width="${f(s*1.2)}" height="${f(s*1.1)}" rx="${f(s*.35)}" fill="${c[0]}" transform="rotate(${f(a)} ${f(x)} ${f(y)})"/>`,
 bean:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s)} ${f(y)} Q${f(x-s)} ${f(y-s*.7)} ${f(x)} ${f(y-s*.6)} Q${f(x+s)} ${f(y-s*.7)} ${f(x+s)} ${f(y)} Q${f(x+s)} ${f(y+s*.65)} ${f(x+s*.3)} ${f(y+s*.55)} Q${f(x)} ${f(y+s*.2)} ${f(x-s*.3)} ${f(y+s*.55)} Q${f(x-s)} ${f(y+s*.65)} ${f(x-s)} ${f(y)}Z" fill="${c[0]}"/><ellipse cx="${f(x-s*.3)}" cy="${f(y-s*.25)}" rx="${f(s*.3)}" ry="${f(s*.13)}" fill="rgba(255,255,255,.3)"/></g>`,
 mushroom:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s*1.2)} ${f(y)} A${f(s*1.2)} ${f(s*1.05)} 0 0 1 ${f(x+s*1.2)} ${f(y)} Z" fill="${c[0]}"/><rect x="${f(x-s*.38)}" y="${f(y-s*.05)}" width="${f(s*.76)}" height="${f(s*1)}" rx="${f(s*.25)}" fill="${c[1]}"/><path d="M${f(x-s*.8)} ${f(y-s*.1)} L${f(x+s*.8)} ${f(y-s*.1)}" stroke="${c[2]}" stroke-width="${f(s*.14)}"/></g>`,
 wedge:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s*1.6)} ${f(y+s*.4)} Q${f(x)} ${f(y-s*1.4)} ${f(x+s*1.6)} ${f(y+s*.4)} Q${f(x)} ${f(y-s*.1)} ${f(x-s*1.6)} ${f(y+s*.4)}Z" fill="${c[0]}" stroke="${c[1]}" stroke-width="${f(s*.3)}" stroke-linejoin="round"/></g>`,
 blob:(x,y,s,a,c,r)=>{let d='';const n=10;for(let i=0;i<=n;i++){const t=i/n*6.283,rr=s*(1+r()*.18);d+=(i?'L':'M')+f(x+Math.cos(t)*rr*1.15)+' '+f(y+Math.sin(t)*rr);}return`<path d="${d}Z" fill="${c[0]}" stroke="${c[1]||c[0]}" stroke-width="${f(s*.08)}" stroke-linejoin="round"/><path d="M${f(x-s*.5)} ${f(y-s*.1)} q${f(s*.5)} ${f(-s*.5)} ${f(s*.9)} ${f(s*.05)}" fill="none" stroke="${c[2]||'rgba(255,255,255,.6)'}" stroke-width="${f(s*.12)}" stroke-linecap="round"/>`;},
 berry:(x,y,s,a,c,r)=>{const col=pick(r,c);return`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="${col}"/><circle cx="${f(x-s*.35)}" cy="${f(y-s*.35)}" r="${f(s*.25)}" fill="rgba(255,255,255,.45)"/>`;},
 nut:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s)} ${f(y)} Q${f(x-s)} ${f(y-s)} ${f(x)} ${f(y-s*.8)} Q${f(x+s*1.1)} ${f(y-s*.9)} ${f(x+s)} ${f(y)} Q${f(x+s)} ${f(y+s)} ${f(x)} ${f(y+s*.8)} Q${f(x-s)} ${f(y+s*.9)} ${f(x-s)} ${f(y)}Z" fill="${c[0]}"/><path d="M${f(x)} ${f(y-s*.7)} L${f(x)} ${f(y+s*.7)}M${f(x-s*.6)} ${f(y-s*.2)} q${f(s*.3)} ${f(s*.3)} 0 ${f(s*.5)}M${f(x+s*.6)} ${f(y-s*.2)} q${f(-s*.3)} ${f(s*.3)} 0 ${f(s*.5)}" fill="none" stroke="${c[1]}" stroke-width="${f(s*.14)}"/></g>`,
 almond:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x)} ${f(y-s*1.2)} Q${f(x+s*.9)} ${f(y)} ${f(x)} ${f(y+s*.9)} Q${f(x-s*.9)} ${f(y)} ${f(x)} ${f(y-s*1.2)}Z" fill="${c[0]}"/><path d="M${f(x)} ${f(y-s*.7)} L${f(x)} ${f(y+s*.5)}" stroke="${c[1]}" stroke-width="${f(s*.12)}"/></g>`,
 ring:(x,y,s,a,c)=>`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="none" stroke="${c[0]}" stroke-width="${f(s*.45)}"/>`,
 dollop:(x,y,s,a,c)=>`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="${c[1]||'#EFE6D4'}"/><circle cx="${f(x-s*.06)}" cy="${f(y-s*.08)}" r="${f(s*.9)}" fill="${c[0]}"/><path d="M${f(x-s*.55)} ${f(y-s*.05)} a${f(s*.55)} ${f(s*.5)} 0 1 1 ${f(s*.9)} ${f(s*.25)} a${f(s*.3)} ${f(s*.25)} 0 1 1 ${f(-s*.4)} ${f(-s*.3)}" fill="none" stroke="${c[2]||'#E5DCC8'}" stroke-width="${f(s*.1)}" stroke-linecap="round"/>`,
 lemon:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s*1.3)} ${f(y)} A${f(s*1.3)} ${f(s*1.3)} 0 0 0 ${f(x+s*1.3)} ${f(y)}Z" fill="#F6D33C"/><path d="M${f(x-s*1.05)} ${f(y+s*.05)} A${f(s*1.05)} ${f(s*1.05)} 0 0 0 ${f(x+s*1.05)} ${f(y+s*.05)}Z" fill="#FBEB93"/>${[0.5,1.2,1.9,2.6].map(t=>`<path d="M${f(x)} ${f(y+s*.08)} L${f(x+Math.cos(t)*s)} ${f(y+Math.sin(t)*s)}" stroke="#F6D33C" stroke-width="${f(s*.12)}"/>`).join('')}</g>`,
 toast:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s*1.1)} ${f(y+s*1.2)} L${f(x-s*1.1)} ${f(y-s*.5)} Q${f(x-s*1.5)} ${f(y-s*1.4)} ${f(x-s*.4)} ${f(y-s*1.45)} Q${f(x)} ${f(y-s*1.7)} ${f(x+s*.4)} ${f(y-s*1.45)} Q${f(x+s*1.5)} ${f(y-s*1.4)} ${f(x+s*1.1)} ${f(y-s*.5)} L${f(x+s*1.1)} ${f(y+s*1.2)}Z" fill="#B97A3E"/><path d="M${f(x-s*.92)} ${f(y+s*1.04)} L${f(x-s*.92)} ${f(y-s*.48)} Q${f(x-s*1.25)} ${f(y-s*1.22)} ${f(x-s*.38)} ${f(y-s*1.26)} Q${f(x)} ${f(y-s*1.48)} ${f(x+s*.38)} ${f(y-s*1.26)} Q${f(x+s*1.25)} ${f(y-s*1.22)} ${f(x+s*.92)} ${f(y-s*.48)} L${f(x+s*.92)} ${f(y+s*1.04)}Z" fill="#E7B56E"/></g>`,
 pancake:(x,y,s,a,c)=>`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="${c[1]}"/><circle cx="${f(x)}" cy="${f(y)}" r="${f(s*.86)}" fill="${c[0]}"/><circle cx="${f(x-s*.1)}" cy="${f(y-s*.05)}" r="${f(s*.5)}" fill="${c[2]}" opacity=".7"/>`,
 muffin:(x,y,s,a,c,r)=>{let o=`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="#D99A3D"/><circle cx="${f(x)}" cy="${f(y)}" r="${f(s*.85)}" fill="#F4C95D"/>`;for(let i=0;i<5;i++){const t=r()*6.28,rr=r()*s*.6;o+=`<rect x="${f(x+Math.cos(t)*rr)}" y="${f(y+Math.sin(t)*rr)}" width="${f(s*.25)}" height="${f(s*.18)}" fill="${pick(r,['#D8392F','#4E9A47','#F28C28'])}"/>`;}return o;},
 bar:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><rect x="${f(x-s*1.6)}" y="${f(y-s)}" width="${f(s*3.2)}" height="${f(s*2)}" rx="${f(s*.3)}" fill="${c[1]}"/><rect x="${f(x-s*1.6)}" y="${f(y-s)}" width="${f(s*3.2)}" height="${f(s*1.7)}" rx="${f(s*.3)}" fill="${c[0]}"/></g>`,
 tube:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s*1.2)} ${f(y-s*.5)} L${f(x+s*.8)} ${f(y-s*.5)} L${f(x+s*1.2)} ${f(y+s*.5)} L${f(x-s*.8)} ${f(y+s*.5)}Z" fill="${c[0]}" stroke="${c[1]}" stroke-width="${f(s*.14)}" stroke-linejoin="round"/><path d="M${f(x-s*.5)} ${f(y-s*.45)}l${f(s*.2)} ${f(s*.9)}M${f(x+s*.1)} ${f(y-s*.45)}l${f(s*.2)} ${f(s*.9)}" stroke="${c[1]}" stroke-width="${f(s*.1)}"/></g>`,
 wave:(x,y,s,a,c)=>`<path d="M${f(x-s*2)} ${f(y)} q${f(s*.5)} ${f(-s*.6)} ${f(s)} 0 t${f(s)} 0 t${f(s)} 0 t${f(s)} 0" fill="none" stroke="${c[0]}" stroke-width="${f(s*.42)}" stroke-linecap="round" transform="rotate(${f(a)} ${f(x)} ${f(y)})"/>`,
 dumpling:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s*1.3)} ${f(y+s*.3)} Q${f(x-s*1.2)} ${f(y-s*1.1)} ${f(x)} ${f(y-s*1)} Q${f(x+s*1.2)} ${f(y-s*1.1)} ${f(x+s*1.3)} ${f(y+s*.3)} Q${f(x)} ${f(y+s*1)} ${f(x-s*1.3)} ${f(y+s*.3)}Z" fill="${c[0]}" stroke="${c[1]}" stroke-width="${f(s*.12)}"/><path d="M${f(x-s)} ${f(y+s*.25)} Q${f(x)} ${f(y+s*.7)} ${f(x+s)} ${f(y+s*.25)}" fill="none" stroke="${c[1]}" stroke-width="${f(s*.12)}"/></g>`,
 crescent:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s*1.4)} ${f(y)} Q${f(x)} ${f(y-s*1.4)} ${f(x+s*1.4)} ${f(y)} Q${f(x)} ${f(y-s*.5)} ${f(x-s*1.4)} ${f(y)}Z" fill="${c[1]}"/><path d="M${f(x-s*1.2)} ${f(y-s*.08)} Q${f(x)} ${f(y-s*1.1)} ${f(x+s*1.2)} ${f(y-s*.08)} Q${f(x)} ${f(y-s*.55)} ${f(x-s*1.2)} ${f(y-s*.08)}Z" fill="${c[0]}"/></g>`,
 fold:(x,y,s,a,c)=>`<g transform="rotate(${f(a)} ${f(x)} ${f(y)})"><path d="M${f(x-s*1.4)} ${f(y-s*.6)} Q${f(x)} ${f(y-s*1.4)} ${f(x+s*1.4)} ${f(y-s*.6)} L${f(x+s*1.2)} ${f(y+s*.8)} Q${f(x)} ${f(y+s*.2)} ${f(x-s*1.2)} ${f(y+s*.8)}Z" fill="${c[0]}"/><path d="M${f(x-s*1.1)} ${f(y-s*.3)} Q${f(x)} ${f(y-s*.9)} ${f(x+s*1.1)} ${f(y-s*.3)}" fill="none" stroke="${c[1]}" stroke-width="${f(s*.14)}"/></g>`,
 olive:(x,y,s,a,c)=>`<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(s)}" ry="${f(s*.8)}" fill="${c[0]}"/><ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(s*.35)}" ry="${f(s*.28)}" fill="${c[1]}"/>`,
 shred:(x,y,s,a,c,r)=>`<path d="M${f(x-s*1.4)} ${f(y)} q${f(s*.7)} ${f(-s*.5)} ${f(s*1.4)} 0 t${f(s*1.4)} 0" fill="none" stroke="${pick(r,c)}" stroke-width="${f(s*.35)}" stroke-linecap="round" transform="rotate(${f(a)} ${f(x)} ${f(y)})"/>`,
};

/* ---------- ингредиенты на тарелке ---------- */
// k: fill (заливка сектора крупой) | piece (россыпь) | big (крупный, 1–3 шт); n — штук на полный круг; s — размер
const I={
 rice:{k:'fill',base:'#FFFBF2',edge:'#EFE7D6',p:'grain',c:['#FFFFFF'],n:150,s:3.4},
 risotto:{k:'fill',base:'#F6E7BE',edge:'#E8D49E',p:'grain',c:['#FFF8E4'],n:140,s:3.4},
 buckwheat:{k:'fill',base:'#8E5B37',edge:'#74462A',p:'dot',c:['#6F4026','#A26B44','#87542F'],n:220,s:2.2},
 bulgur:{k:'fill',base:'#E3C384',edge:'#D2AE69',p:'dot',c:['#CFA45E','#EBD19A'],n:220,s:2},
 couscous:{k:'fill',base:'#F0D58E',edge:'#E2C274',p:'dot',c:['#E2BD62','#F7E2A6'],n:240,s:1.8},
 quinoa:{k:'fill',base:'#EBD9AC',edge:'#DCC48E',p:'dot',c:['#D9C18A','#F6EACB','#C9A86E'],n:220,s:2},
 pasta:{k:'fill',base:'#F6D985',edge:'#E8C467',p:'tube',c:['#F4CD62','#D9A93D'],n:38,s:7},
 noodles:{k:'fill',base:'#F2D891',edge:'#E5C576',p:'wave',c:['#F7E3A6'],n:40,s:7},
 ricenoodles:{k:'fill',base:'#F6EEDA',edge:'#E9DDC1',p:'wave',c:['#FFFBF0'],n:40,s:7},
 mash:{k:'big',p:'blob',c:['#F7E3A0','#E8CC7A','#FFF3C8'],n:1,s:34},
 meatsauce:{k:'big',p:'blob',c:['#A53A26','#8A2E1E','#C85A3E'],n:1,s:30},
 lentil:{k:'piece',p:'dot',c:['#D9692B','#F09A4E'],n:60,s:2.4},
 chicken:{k:'piece',p:'slice',c:['#ECC690','#B77B45'],n:9,s:9},
 turkey:{k:'piece',p:'slice',c:['#EFD2A8','#C08A55'],n:9,s:9},
 pork:{k:'piece',p:'slice',c:['#E3AD86','#A4643C'],n:8,s:9},
 beef:{k:'piece',p:'chunk',c:['#7A3F2B','#A0604A'],n:12,s:7},
 turkeyham:{k:'piece',p:'fold',c:['#F2A9A0','#D98377'],n:6,s:11},
 meatball:{k:'piece',p:'ball',c:['#94553A','#6E3A25'],n:9,s:9},
 cutlet:{k:'big',p:'patty',c:['#B4703D','#7E4A26'],n:2,s:17},
 falafel:{k:'piece',p:'ball',c:['#9C7A3A','#6E5626'],n:9,s:9},
 salmon:{k:'big',p:'fillet',c:['#F2895E','#FFD7C2'],n:1,s:16},
 fish:{k:'big',p:'flake',c:['#FBF5E8','#E6DCC6'],n:2,s:18},
 tuna:{k:'piece',p:'flake',c:['#E8BBA0','#C9937A'],n:6,s:8},
 shrimp:{k:'piece',p:'shrimp',c:['#F59B78','#FFD0BC'],n:9,s:7},
 egghalf:{k:'big',p:'egghalf',c:['#F7B528'],n:2,s:13},
 friedegg:{k:'big',p:'friedegg',c:[],n:2,s:16},
 egg:{k:'piece',p:'blob',c:['#FBE38B','#F2CF5C','#FFF3B8'],n:5,s:9},
 tofu:{k:'piece',p:'cube',c:['#F6EBCC','#D9C291'],n:12,s:6},
 broccoli:{k:'piece',p:'floret',c:['#3F8C3A','#5DAA4E','#8BBE6A'],n:10,s:8},
 cauliflower:{k:'piece',p:'floret',c:['#F3E9CC','#FFF8E6','#D9CDA8'],n:10,s:8},
 lettuce:{k:'piece',p:'leaf',c:['#7DBE5A','#5EA548','#9BD06E'],n:12,s:10},
 spinach:{k:'piece',p:'leaf',c:['#2F7A35','#3F8C3A'],n:12,s:7},
 arugula:{k:'piece',p:'leaf',c:['#4C9A3C','#3B8A33'],n:14,s:6},
 cabbage:{k:'piece',p:'shred',c:['#D7EAB0','#C4E09A','#E9F2CC'],n:30,s:5},
 tomato:{k:'piece',p:'tomato',c:[],n:7,s:9},
 cherry:{k:'piece',p:'cherry',c:[],n:9,s:6},
 cucumber:{k:'piece',p:'disc',c:['#E3F3CB','#3E8F4A','#B9D99A'],n:10,s:8},
 zucchini:{k:'piece',p:'disc',c:['#F1F3CF','#6E9F3B','#D8E2A2'],n:9,s:9},
 eggplant:{k:'piece',p:'disc',c:['#EBDDB8','#5B2C5E','#C9B489'],n:8,s:9},
 carrot:{k:'piece',p:'disc',c:['#F7A13E','#E7801F'],n:12,s:5},
 pepper:{k:'piece',p:'strip',c:['#E3402F','#F5B82E','#59A14F'],n:14,s:7},
 avocado:{k:'big',p:'avo',c:[],n:1,s:10},
 corn:{k:'piece',p:'kernel',c:['#F5C842'],n:40,s:3.2},
 beans:{k:'piece',p:'bean',c:['#8A2C2F'],n:24,s:4.5},
 bean:{k:'piece',p:'bean',c:['#8A2C2F','#9E4A3A'],n:34,s:4.5},
 chickpea:{k:'piece',p:'ball',c:['#E7C58C','#C9A263'],n:30,s:4.2},
 peas:{k:'piece',p:'ball',c:['#86C657','#5E9E3A'],n:34,s:3.8},
 greenbeans:{k:'piece',p:'strip',c:['#5E9E3E','#4E8C33'],n:16,s:7},
 mushroom:{k:'piece',p:'mushroom',c:['#E0C9A6','#F2E6D2','#B79A75'],n:10,s:7},
 potato:{k:'piece',p:'wedge',c:['#F3D27A','#D9A94A'],n:9,s:9},
 sweetpotato:{k:'piece',p:'wedge',c:['#F49A44','#D96F24'],n:9,s:9},
 pumpkin:{k:'piece',p:'cube',c:['#F4A043','#D97F25'],n:12,s:6},
 beet:{k:'piece',p:'strip',c:['#8E1F3F','#A8324F'],n:16,s:6},
 berries:{k:'piece',p:'berry',c:['#3F4BA8','#7E2A5D','#D8344A','#2F3A86'],n:22,s:5},
 banana:{k:'piece',p:'disc',c:['#FFF3C2','#F2D36B'],n:8,s:7},
 appleslice:{k:'piece',p:'crescent',c:['#FBE3A2','#D9443A'],n:10,s:10},
 nuts:{k:'piece',p:'nut',c:['#A66C3A','#7D4E26'],n:8,s:6},
 almond:{k:'piece',p:'almond',c:['#B7773F','#8C5527'],n:18,s:6},
 cottage:{k:'big',p:'blob',c:['#FFFDF5','#EFE7D6','#F4EEDF'],n:1,s:26},
 yogurt:{k:'big',p:'dollop',c:['#FFFFFF','#EDE6D8','#E2DACA'],n:1,s:16},
 sourcream:{k:'big',p:'dollop',c:['#FFFDF6','#EDE3CF','#E0D6C0'],n:1,s:12},
 cream:{k:'big',p:'dollop',c:['#FFF8EA','#EDDFC5','#E3D2B2'],n:1,s:13},
 hummus:{k:'big',p:'blob',c:['#EBCF97','#D9B979','#C59A4C'],n:1,s:22},
 pancake:{k:'big',p:'pancake',c:['#E2A458','#B9732F','#F0C27A'],n:3,s:21},
 muffin:{k:'piece',p:'muffin',c:[],n:5,s:13},
 casserole:{k:'big',p:'bar',c:['#F6D98C','#D9A54A'],n:2,s:14},
 crouton:{k:'piece',p:'cube',c:['#E9B566','#C58A3A'],n:10,s:4},
 dumpling:{k:'piece',p:'dumpling',c:['#FBF1DC','#E6D5B2'],n:10,s:9},
 olive:{k:'piece',p:'olive',c:['#3A3326','#7B6A45'],n:8,s:4.5},
 oatflakes:{k:'piece',p:'speck',c:['#E8D3A3','#D9BE84'],n:30,s:4.5},
 lemon:{k:'big',p:'lemon',c:[],n:1,s:12},
 toast:{k:'big',p:'toast',c:[],n:2,s:22},
 mozzarella:{k:'piece',p:'disc',c:['#FFFDF6','#F0E6CE'],n:7,s:10},
 feta:{k:'piece',p:'cube',c:['#FFFFFF','#E9E2D2'],n:10,s:4},
 cheese:{k:'piece',p:'cube',c:['#F7D35C','#E2B93A'],n:12,s:3.5},
 polenta:{k:'fill',base:'#F5D25E',edge:'#E2B83E',p:'dot',c:['#EDC24A','#FBE38B'],n:200,s:1.8},
 barley:{k:'fill',base:'#E8DCC0',edge:'#D6C6A2',p:'grain',c:['#F4ECD8','#DCCDA8'],n:150,s:3},
 greenlentil:{k:'piece',p:'dot',c:['#7A6A3A','#958348','#5E5230'],n:60,s:2.6},
 blackbean:{k:'piece',p:'bean',c:['#2B2426','#3E3236'],n:30,s:4.5},
 whitebean:{k:'piece',p:'bean',c:['#F3EAD6','#E3D6B8'],n:30,s:4.8},
 onion:{k:'piece',p:'ring',c:['#D9B6D6','#F2E6EE'],n:10,s:7},
 leek:{k:'piece',p:'ring',c:['#B8D98A','#E6F0C8'],n:12,s:6},
 radish:{k:'piece',p:'disc',c:['#FFF6F6','#D63A5A','#F7DADF'],n:10,s:6},
 asparagus:{k:'piece',p:'strip',c:['#6FA644','#5B9236','#86B85A'],n:12,s:9},
 kale:{k:'piece',p:'leaf',c:['#2F5E2E','#3E7038','#4C7F3F'],n:12,s:8},
 celery:{k:'piece',p:'speck',c:['#B9D98A','#A6CC72'],n:24,s:5},
 pickle:{k:'piece',p:'disc',c:['#D6DE9A','#5E7A2E','#B8C47A'],n:9,s:7},
 orange:{k:'piece',p:'disc',c:['#FBB040','#F08A1C','#FFD38A'],n:7,s:10},
 pear:{k:'piece',p:'crescent',c:['#F4EBC0','#B9C74A'],n:9,s:10},
 raisin:{k:'piece',p:'dot',c:['#4A2A2E','#6B3A3A'],n:24,s:2.6},
 peanut:{k:'piece',p:'nut',c:['#D9A867','#B9824A'],n:14,s:4},
 cashew:{k:'piece',p:'crescent',c:['#F1D9A8','#D8BC86'],n:12,s:6},
 pineapple:{k:'piece',p:'cube',c:['#F9DC5C','#E9C23A'],n:12,s:5},
 paneer:{k:'piece',p:'cube',c:['#FFF8E8','#EADFC6'],n:12,s:5.5},
 popcorn:{k:'piece',p:'blob',c:['#FFF6DC','#F2DFA8'],n:30,s:5},
 chips:{k:'piece',p:'wedge',c:['#F2C14E','#D9A23A'],n:10,s:9},
 brussels:{k:'piece',p:'ball',c:['#86B653','#5E8F33'],n:14,s:7},
 springroll:{k:'piece',p:'tube',c:['#F6EEDA','#D8C7A2'],n:6,s:12},
 stuffedpepper:{k:'big',p:'stuffed',c:[],n:2,s:28},
 burger:{k:'big',p:'burger',c:[],n:1,s:34},
 bakedapple:{k:'big',p:'bakedapple',c:[],n:1,s:42},
 wrap:{k:'big',p:'wrap',c:[],n:2,s:30},
};
// посыпка поверх всего
const G={
 sesame:{c:['#F6E7C2','#2B2622'],s:1.6,n:40},
 herbs:{c:['#3F8C3A','#5FA04E'],s:1.8,n:30},
 dill:{c:['#5FA04E','#7DB863'],s:1.6,n:36},
 parsley:{c:['#2F7A35','#4E9A47'],s:2,n:28},
 cilantro:{c:['#3D8F3F','#5DAA4E'],s:2,n:28},
 basil:{c:['#2E7A33'],s:5,n:6,p:'leaf'},
 greenonion:{c:['#6DB55A'],s:2.4,n:22,p:'ring'},
 chiliflakes:{c:['#D7261E','#F05A2A'],s:1.6,n:26},
 paprika:{c:['#C8381E','#E2552E'],s:1.5,n:36},
 cinnamon:{c:['#8B5A2B','#A0703F'],s:1.5,n:40},
 chia:{c:['#2F2A2A','#5B5150','#D8D0C4'],s:1.4,n:46,p:'dot'},
 seeds:{c:['#4F7A2C','#6E9B3E'],s:2.6,n:16,p:'almond'},
 parmesan:{c:['#FFF6D8','#F2E3B0'],s:2.2,n:34},
 feta:{c:['#FFFFFF','#F3EEE2'],s:3,n:14,p:'cube'},
 nuts:{c:['#A66C3A','#7D4E26'],s:4,n:8,p:'nut'},
 mint:{c:['#3FA45A','#5CBF72'],s:4,n:7,p:'leaf'},
 peanuts:{c:['#D9A867','#B9824A'],s:3,n:12,p:'nut'},
};

const BG=['#FFE3C9','#DDEFD9','#DCE8F7','#F4DDF0','#FFF0BF','#E6E0FA','#FBD9D3'];

function scatter(r,cx,cy,R,a0,a1,r0,n,s,inside,sp){
  const pts=[];let tries=0;
  while(pts.length<n&&tries<n*30){tries++;
    const t=a0+(a1-a0)*r(), rr=Math.sqrt(r0*r0+(R*R-r0*r0)*r());
    const x=cx+Math.cos(t)*rr,y=cy+Math.sin(t)*rr;
    if(inside&&!inside(x,y))continue;
    const md=s*(sp||(n>60?.9:1.7));
    if(pts.some(p=>(p[0]-x)**2+(p[1]-y)**2<md*md)&&tries<n*20)continue;
    pts.push([x,y]);
  }
  return pts;
}
function drawItem(name,x,y,r,scale){
  const it=I[name]; if(!it) return '';
  const s=it.s*(scale||1)*(it.k==='piece'?1.45:it.k==='fill'?1.12:1.1), a=r()*360;
  if(SPECIAL[it.p]) return SPECIAL[it.p](x,y,s,a,r);
  return P[it.p](x,y,s*(.85+r()*.3),a,it.c,r);
}
const SPECIAL={
 stuffed:(x,y,s,a,r)=>`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="#C92F25"/><circle cx="${f(x)}" cy="${f(y)}" r="${f(s*.78)}" fill="#E8483B"/><circle cx="${f(x)}" cy="${f(y)}" r="${f(s*.62)}" fill="#F2D06A"/>${[0,1,2,3,4,5].map(i=>`<circle cx="${f(x+Math.cos(i)*s*.32)}" cy="${f(y+Math.sin(i)*s*.32)}" r="${f(s*.12)}" fill="#E9B83E"/>`).join('')}<rect x="${f(x-s*.12)}" y="${f(y-s*1.15)}" width="${f(s*.24)}" height="${f(s*.4)}" rx="${f(s*.1)}" fill="#4E8C33"/>`,
 burger:(x,y,s,a,r)=>{let o=`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s*1.08)}" fill="#7DBE5A"/><circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="#C47A31"/><circle cx="${f(x-s*.05)}" cy="${f(y-s*.06)}" r="${f(s*.9)}" fill="#E3A048"/><ellipse cx="${f(x-s*.35)}" cy="${f(y-s*.4)}" rx="${f(s*.35)}" ry="${f(s*.18)}" fill="rgba(255,255,255,.25)"/>`;for(let i=0;i<18;i++){const t=r()*6.28,rr=Math.sqrt(r())*s*.75;o+=P.grain(x+Math.cos(t)*rr,y+Math.sin(t)*rr,1.6,r()*180,['#FBF1D8']);}return o;},
 bakedapple:(x,y,s,a,r)=>`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="#A9271F"/><circle cx="${f(x-s*.06)}" cy="${f(y-s*.06)}" r="${f(s*.9)}" fill="#D2443A"/><ellipse cx="${f(x-s*.4)}" cy="${f(y-s*.45)}" rx="${f(s*.25)}" ry="${f(s*.13)}" fill="rgba(255,255,255,.35)"/><circle cx="${f(x)}" cy="${f(y)}" r="${f(s*.42)}" fill="#FFF8EA"/><circle cx="${f(x+s*.05)}" cy="${f(y+s*.05)}" r="${f(s*.25)}" fill="#F3E7CC"/>`,
 wrap:(x,y,s,a,r)=>{const cols=['#ECC690','#7DBE5A','#E8483B','#E3F3CB','#FFFDF6','#F2A9A0'];let o=`<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="#E9C98E"/><circle cx="${f(x)}" cy="${f(y)}" r="${f(s*.86)}" fill="#F6E4B8"/>`;for(let i=0;i<14;i++){const t=r()*6.28,rr=Math.sqrt(r())*s*.62;o+=`<circle cx="${f(x+Math.cos(t)*rr)}" cy="${f(y+Math.sin(t)*rr)}" r="${f(s*(.16+r()*.12))}" fill="${pick(r,cols)}"/>`;}return o+`<path d="M${f(x-s*.86)} ${f(y)} A${f(s*.86)} ${f(s*.86)} 0 0 1 ${f(x)} ${f(y-s*.86)}" fill="none" stroke="#E9C98E" stroke-width="${f(s*.08)}"/>`;},
};

/* ---------- посуда ---------- */
function vesselShadow(cx,cy,R){return `<ellipse cx="${cx+6}" cy="${cy+10}" rx="${R}" ry="${R}" fill="${INK}" opacity=".14"/>`;}
function plate(cx,cy,R){return vesselShadow(cx,cy,R)+`<circle cx="${cx}" cy="${cy}" r="${R}" fill="#FFFDF8" stroke="${INK}" stroke-width="3"/><circle cx="${cx}" cy="${cy}" r="${R*.8}" fill="#F3EADA" stroke="#E6DBC6" stroke-width="2"/>`;}
function bowl(cx,cy,R,inner){return vesselShadow(cx,cy,R)+`<circle cx="${cx}" cy="${cy}" r="${R}" fill="${inner?'#FFFDF8':'#FFFDF8'}" stroke="${INK}" stroke-width="3"/><circle cx="${cx}" cy="${cy}" r="${R*.86}" fill="#EFE7D8"/><path d="M${cx-R*.95} ${cy-R*.1} A${R*.95} ${R*.95} 0 0 1 ${cx+R*.3} ${cy-R*.9}" fill="none" stroke="#fff" stroke-width="4" stroke-linecap="round" opacity=".8"/>`;}
function pan(cx,cy,R){return `<rect x="${cx+R*.75}" y="${cy+R*.45}" width="${R*1.05}" height="${R*.24}" rx="${R*.12}" fill="#3A2F2A" stroke="${INK}" stroke-width="3" transform="rotate(35 ${cx+R*.75} ${cy+R*.45})"/>`+vesselShadow(cx,cy,R)+`<circle cx="${cx}" cy="${cy}" r="${R}" fill="#4A403A" stroke="${INK}" stroke-width="3"/><circle cx="${cx}" cy="${cy}" r="${R*.9}" fill="#2F2824"/>`;}

/* ---------- композиции ---------- */
function compose(spec,id){
  const r=rng(hash(id));
  const [vessel,base,itemsS,garnS]=spec.split('|');
  const items=(itemsS||'').split(',').filter(Boolean), garn=(garnS||'').split(',').filter(Boolean);
  const bg=BG[hash(id+'bg')%BG.length];
  let o=`<rect width="400" height="300" fill="${bg}"/>`;
  // ткань-скатерть: лёгкие диагонали
  o+=`<g opacity=".18" stroke="#fff" stroke-width="10">${[...Array(14)].map((_,i)=>`<path d="M${i*44-120} 0 L${i*44+180} 300"/>`).join('')}</g>`;
  const cx=200,cy=148;
  if(vessel==='glass'||vessel==='jar') return o+side(vessel,base,items,garn,r);
  if(vessel==='board') return o+board(items,garn,r);
  let R, inner;
  if(vessel==='plate'){o+=plate(cx,cy,118);R=92;}
  else if(vessel==='pan'){o+=pan(cx,cy,112);R=98;}
  else if(vessel==='pizza'){o+=vesselShadow(cx,cy,120)+`<circle cx="${cx}" cy="${cy}" r="120" fill="#C89B62" stroke="${INK}" stroke-width="3"/><circle cx="${cx}" cy="${cy}" r="104" fill="#E9B666"/><circle cx="${cx}" cy="${cy}" r="92" fill="#C8432C"/><circle cx="${cx}" cy="${cy}" r="88" fill="#D9552F" opacity=".7"/>`;R=86;}
  else {o+=bowl(cx,cy,118);R=100;}
  if(base) o+=`<circle cx="${cx}" cy="${cy}" r="${R}" fill="${base}"/>`+(vessel==='soup'?`<ellipse cx="${cx-R*.3}" cy="${cy-R*.45}" rx="${R*.35}" ry="${R*.1}" fill="#fff" opacity=".22" transform="rotate(-20 ${cx} ${cy})"/>`:'');
  const fills=items.filter(n=>I[n]&&I[n].k==='fill');
  const scatterMode = vessel==='soup'||vessel==='pan'||vessel==='pizza'||(vessel==='bowl'&&!fills.length&&base);
  const inside=(x,y)=>(x-cx)**2+(y-cy)**2<(R-6)**2;
  if(scatterMode){
    const bigs=[];
    items.forEach(n=>{const it=I[n];if(!it)return;
      if(it.k==='big'){for(let i=0;i<it.n;i++)bigs.push(n);return;}
      const dens={soup:.5,pan:.6,pizza:.7,bowl:.6}[vessel]||.6, nItems=items.filter(m=>I[m]&&I[m].k!=='big').length||1;
      const ss=it.s*1.45, area=Math.PI*(R-8)**2*dens/nItems;
      const cnt=Math.min(90,Math.max(3,Math.round(area/(ss*ss*3.4))));
      scatter(r,cx,cy,R-8,0,6.283,0,cnt,ss,inside,1.25).forEach(([x,y])=>o+=drawItem(n,x,y,r));
    });
    bigs.forEach((n,i)=>{const t=-1+i*2.2+r()*.4,rr=bigs.length>1?R*.38:R*.05;o+=drawItem(n,cx+Math.cos(t)*rr,cy+Math.sin(t)*rr,r,vessel==='soup'?1.6:bigs.length>2?.9:1.2);});
  } else {
    // секторы как в боуле
    const w=items.map(n=>I[n]&&I[n].k==='fill'?1.5:1), tot=w.reduce((a,b)=>a+b,0);
    let a=-Math.PI/2-.4+r()*.8;
    const secs=items.map((n,i)=>{const a0=a;a+=w[i]/tot*6.283;return[n,a0,a];});
    // заливки
    secs.forEach(([n,a0,a1])=>{const it=I[n];if(!it||it.k!=='fill')return;
      const single=items.length===1;
      if(single){o+=`<circle cx="${cx}" cy="${cy}" r="${R-4}" fill="${it.base}"/>`;}
      else{let d=`M${f(cx+Math.cos((a0+a1)/2)*6)} ${f(cy+Math.sin((a0+a1)/2)*6)}`;const st=14;for(let i=0;i<=st;i++){const t=a0+.03+(a1-a0-.06)*i/st,rr=R-5-r()*4;d+=` L${f(cx+Math.cos(t)*rr)} ${f(cy+Math.sin(t)*rr)}`;}o+=`<path d="${d}Z" fill="${it.base}" stroke="${it.edge}" stroke-width="2" stroke-linejoin="round"/>`;}
      const share=single?1:(a1-a0)/6.283;
      scatter(r,cx,cy,R-9,single?0:a0+.08,single?6.283:a1-.08,8,Math.round(it.n*share*1.2),it.s,inside).forEach(([x,y])=>o+=drawItem(n,x,y,r));
    });
    secs.forEach(([n,a0,a1])=>{const it=I[n];if(!it||it.k==='fill')return;
      const share=items.length===1?1:(a1-a0)/6.283;
      if(it.k==='big'){const cnt=Math.min(it.n,items.length===1?3:2);const m=(a0+a1)/2;
        for(let i=0;i<cnt;i++){const t=m+(i-(cnt-1)/2)*(a1-a0)*.32,rr=items.length===1?(cnt>1?R*.4:0):R*.52;o+=drawItem(n,cx+Math.cos(t)*rr,cy+Math.sin(t)*rr,r,items.length===1?1.3:items.length<=3?1.5:1.15);}
        return;}
      const ss=it.s*1.45, area=share*Math.PI*((R-10)**2-14**2);
      const cnt=Math.min(80,Math.max(3,Math.round(area*.95/(ss*ss*3.2))));
      scatter(r,cx,cy,R-10,a0+.1,a1-.1,12,cnt,ss,inside,1.15).forEach(([x,y])=>o+=drawItem(n,x,y,r));
    });
  }
  garn.forEach(g=>o+=garnish(g,cx,cy,R-8,r,inside));
  return o;
}
function garnish(g,cx,cy,R,r,inside){
  const d=G[g]; if(!d) return '';
  const prim=P[d.p||'speck'];
  return scatter(r,cx,cy,R,0,6.283,0,d.n,d.s*.6,inside).map(([x,y])=>prim(x,y,d.s,r()*180,d.c,r)).join('');
}
function board(items,garn,r){
  let o=`<rect x="56" y="58" width="300" height="196" rx="26" fill="${INK}" opacity=".14"/><rect x="48" y="48" width="300" height="196" rx="26" fill="#D9A46A" stroke="${INK}" stroke-width="3"/>`;
  o+=[...Array(6)].map((_,i)=>`<path d="M70 ${78+i*30} q60 ${r()*8-4} 130 0 t130 0" fill="none" stroke="#C68E52" stroke-width="2" opacity=".6"/>`).join('');
  o+=`<circle cx="328" cy="146" r="8" fill="#B67F45" stroke="${INK}" stroke-width="2"/>`;
  const toppings=items.filter(n=>n!=='toast'&&n!=='wrap');
  if(items.includes('wrap')){
    [[146,150],[252,142]].forEach(([x,y])=>o+=SPECIAL.wrap(x,y,54,0,r));
  } else {
    const spots=items.includes('toast')?[[146,150,-7],[250,148,6]]:[[198,148,0]];
    spots.forEach(([x,y,a])=>{
      o+=P.toast(x,y,40,a,[]);
      const ins=(px,py)=>Math.abs(px-x)<32&&Math.abs(py-y-2)<40;
      toppings.forEach(n=>{const it=I[n];if(!it)return;
        if(it.k==='big'){o+=drawItem(n,x+r()*6-3,y+4,r,.85);return;}
        scatter(r,x,y+4,30,0,6.283,0,Math.max(4,Math.min(14,Math.round(900/((it.s*2)**2)))),it.s,ins,1).forEach(([px,py])=>o+=drawItem(n,px,py,r,.75));
      });
      garn.forEach(g=>{const d=G[g];if(!d)return;const prim=P[d.p||'speck'];scatter(r,x,y+4,30,0,6.283,0,Math.round(d.n*.3),d.s*.6,ins).forEach(([px,py])=>o+=prim(px,py,d.s,r()*180,d.c,r));});
    });
  }
  return o;
}
function side(kind,base,items,garn,r){
  const cx=200; let o='';
  if(kind==='glass'){
    o+=`<ellipse cx="${cx+6}" cy="262" rx="62" ry="10" fill="${INK}" opacity=".14"/>`;
    o+=`<path d="M150 52 L162 256 Q163 264 172 264 L228 264 Q237 264 238 256 L250 52Z" fill="#FFFFFF" fill-opacity=".55" stroke="${INK}" stroke-width="3"/>`;
    o+=`<path d="M155 86 L165 254 Q166 259 172 259 L228 259 Q234 259 235 254 L245 86Z" fill="${base}"/>`;
    o+=`<path d="M155 86 Q200 74 245 86" fill="${base}" stroke="#fff" stroke-opacity=".5" stroke-width="3"/>`;
    o+=`<rect x="214" y="20" width="10" height="120" rx="5" fill="#F2385A" transform="rotate(14 219 80)" stroke="${INK}" stroke-width="2"/>`;
    o+=`<path d="M170 100 L178 240" stroke="#fff" stroke-width="6" stroke-linecap="round" opacity=".35"/>`;
    items.forEach(n=>{const it=I[n];if(!it)return;for(let i=0;i<3;i++)o+=drawItem(n,176+i*22+r()*6,80+r()*6,r,1.1);});
  } else {
    o+=`<ellipse cx="${cx+6}" cy="266" rx="74" ry="10" fill="${INK}" opacity=".14"/>`;
    o+=`<rect x="128" y="74" width="144" height="190" rx="26" fill="#FFFFFF" fill-opacity=".55" stroke="${INK}" stroke-width="3"/>`;
    o+=`<rect x="138" y="150" width="124" height="104" rx="18" fill="${base}"/>`;
    o+=`<rect x="138" y="118" width="124" height="40" fill="#FFFDF7"/>`;
    o+=[...Array(26)].map(()=>`<circle cx="${f(146+r()*108)}" cy="${f(160+r()*88)}" r="1.6" fill="#BFA47A" opacity=".7"/>`).join('');
    o+=`<rect x="120" y="50" width="160" height="30" rx="10" fill="#F2385A" stroke="${INK}" stroke-width="3"/>`;
    o+=`<path d="M144 96 L144 236" stroke="#fff" stroke-width="7" stroke-linecap="round" opacity=".4"/>`;
    items.forEach(n=>{const it=I[n];if(!it)return;for(let i=0;i<5;i++)o+=drawItem(n,152+i*24+r()*6,108+r()*10,r,1.05);});
    garn.forEach(g=>{const d=G[g];if(!d)return;const prim=P[d.p||'speck'];for(let i=0;i<14;i++)o+=prim(146+r()*108,100+r()*20,d.s,r()*180,d.c,r);});
  }
  return o;
}
const cache={};
window.dishArt=function(spec,id){
  const key=id+'§'+spec;
  if(cache[key]) return cache[key];
  const svg=`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 300">${compose(spec,id)}</svg>`;
  return cache[key]='data:image/svg+xml;charset=utf-8,'+encodeURIComponent(svg);
};
window.ART_ITEMS=Object.keys(I); window.ART_GARNISH=Object.keys(G);
})();
