'use strict';
// Read only. Neither WebView database is cleared or converted in place.
async function transferWindows(){
  const status=app.querySelector('.loading');
  const title=fa?'انتقال کتابخانه به اسپول ۲':'Moving your library to Spool 2';
  status.dir=fa?'rtl':'ltr';
  status.textContent=title+'…';
  await host('bridgeBegin');
  async function send(text,font){
    for(let i=0;i<text.length;){
      let end=Math.min(text.length,i+262144);
      if(end<text.length&&/[\uD800-\uDBFF]/.test(text[end-1]))end--;
      await host('bridgeBlock',{part:text.slice(i,end),last:end===text.length,font});
      i=end;
    }
  }
  for(const key of await vault('getAllKeys')){
    if(!key.startsWith('font:'))continue;
    const font=await vault('get',key);
    if(!font?.data?.byteLength||key!=='font:'+font.key)throw Error('Missing font');
    const data=await new Promise((ok,no)=>{
      const r=new FileReader();
      r.onload=()=>ok(r.result.split(',')[1]);r.onerror=()=>no(r.error);
      r.readAsDataURL(new Blob([font.data]));
    });
    await send(data,font.key);
  }
  for(const [i,row] of library.entries()){
    status.textContent=title+' · '+(i+1)+' / '+library.length;
    const d=clone(row.doc);d[8]=!!row.template;
    await send(projectText([d],'project'));
  }
  const draft=await vault('get','draft');
  if(draft)await send(projectText([draft.doc],'project'));
  const [color,black]=JSON.parse(localStorage.getItem('look')||'[0,false]');
  const automatic=['check','download'].every(k=>localStorage.getItem('updates.'+k)!=='off');
  const prefs=[library.length,draft?library.findIndex(r=>r.id===draft.docId):false,
    fa,night,current,color,!!black,...viewSettings,automatic];
  status.textContent=fa?'در حال باز کردن اسپول ۲…':'Opening Spool 2…';
  await host('bridgeFinish',{prefs});
}
