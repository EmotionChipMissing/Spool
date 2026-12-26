'use strict';
// A single frame of the outgoing palette belongs to the WebView compositor.
// The live page, including scroll position and current results, stays mounted.
const motionPreference=matchMedia('(prefers-reduced-motion: reduce)');
let themeTransition=null;
function switchPalette(button){
  const root=document.documentElement;
  let applied=false;
  function commit(){
    if(applied)return;
    applied=true;
    night=!night;
    remember();
    button.title=t(night?'Light mode':'Dark mode');
    button.setAttribute('aria-label',button.title);
    button.innerHTML=icon(night?'sun':'moon');
  }
  if(themeTransition){
    const active=themeTransition;
    active.skipTransition();
    return active.finished.then(commit,commit);
  }
  if(motionPreference.matches||!document.startViewTransition){commit();return;}
  const box=button.getBoundingClientRect();
  const x=box.left+box.width/2,y=box.top+box.height/2;
  const far=Math.hypot(Math.max(x,innerWidth-x),Math.max(y,innerHeight-y));
  root.style.setProperty('--origin-x',x+'px');
  root.style.setProperty('--origin-y',y+'px');
  root.style.setProperty('--radius',Math.ceil(far)+'px');
  const burst=document.createElement('div');
  burst.className='sunburst';
  burst.setAttribute('aria-hidden','true');
  burst.innerHTML=`<svg width="160" height="160" viewBox="-80 -80 160 160" fill="currentColor">
    ${Array.from({length:12},(_,i)=>`<g transform="rotate(${30*i})">${i%2?
      '<circle cx="55" cy="0" r="3"/>':'<path d="M43 0 Q57 -2 59 -15 Q61 -2 75 0 Q61 2 59 15 Q57 2 43 0"/>'}</g>`).join('')}
  </svg>`;
  const ring=document.createElement('div');
  ring.className='wave-ring';
  ring.setAttribute('aria-hidden','true');
  root.style.setProperty('--extent',String(Math.ceil(far)/128));
  const wave=document.startViewTransition(()=>{
    commit();
    document.body.append(burst,ring);
  });
  themeTransition=wave;
  wave.ready.catch(()=>{}); // Fast repeat clicks or resizing can cancel the snapshot.
  wave.finished.finally(()=>{
    burst.remove();ring.remove();
    if(themeTransition===wave)themeTransition=null;
  });
}

// Read all visible positions in one pass. Interrupting a tween therefore
// redirects each visible result from its on-screen position, even mid-flight.
function visibleResults(grid){
  const clip=(grid.closest('.workspace')||grid).getBoundingClientRect();
  const items=new Map();
  for(const node of grid.children){
    if(!node.dataset.act)continue;
    const rect=node.getBoundingClientRect();
    if(rect.top>=Math.min(clip.bottom,innerHeight))break;
    if(rect.bottom>Math.max(clip.top,0))items.set(node.dataset.act,{node,rect});
  }
  return items;
}

let resultTimeline=null;
function moveResults(id,change){
  const before=el(id);
  const old=before&&!motionPreference.matches?visibleResults(before):null;
  resultTimeline?.progress(1).kill();
  resultTimeline=null;
  document.querySelectorAll('.departing').forEach(x=>x.remove());
  change();
  const grid=el(id);
  if(!old||!grid)return;
  const next=visibleResults(grid);
  const tl=resultTimeline=gsap.timeline({defaults:{ease:'power2.out'}});
  let entering=0;
  for(const [key,{node,rect}] of next){
    const from=old.get(key)?.rect;
    old.delete(key);
    if(from){
      const x=from.left-rect.left,y=from.top-rect.top;
      if(Math.abs(x)+Math.abs(y)>.5)
        tl.fromTo(node,{x,y},{x:0,y:0,duration:.28,clearProps:'transform'},0);
    }else{
      tl.fromTo(node,{y:14,opacity:0,scale:.955},
        {y:0,opacity:1,scale:1,duration:.21,clearProps:'transform,opacity'},.035+Math.min(entering++,7)*.009);
    }
  }
  // Old cards disappear quickly. They never own focus or respond to a click.
  const leaving=[];
  for(const {node,rect} of old.values()){
    delete node.dataset.act;
    node.querySelectorAll('[id]').forEach(x=>x.removeAttribute('id'));
    node.inert=true;
    node.classList.add('departing');
    node.setAttribute('aria-hidden','true');
    Object.assign(node.style,{left:rect.left+'px',top:rect.top+'px',width:rect.width+'px',height:rect.height+'px',
      transform:'none',opacity:'1'});
    (grid.closest('dialog')||document.body).append(node);
    leaving.push(node);
  }
  if(leaving.length){
    tl.fromTo(leaving,{opacity:.78,scale:1},{opacity:0,scale:.94,duration:.12,
      onComplete:()=>leaving.forEach(x=>x.remove())},0);
  }
  tl.eventCallback('onComplete',()=>{if(resultTimeline===tl)resultTimeline=null;});
}
motionPreference.addEventListener('change',()=>{
  if(motionPreference.matches){
    themeTransition?.skipTransition();
    resultTimeline?.progress(1);
  }
});
