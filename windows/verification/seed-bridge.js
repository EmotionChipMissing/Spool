// Loaded only in a copy of the isolated self-test site.
async function selfTest(){
  try{
    const data=await (await fetch('content/fonts/DMSans.ttf')).arrayBuffer();
    const key=Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',data)),b=>b.toString(16).padStart(2,'0')).join('');
    const canvas=document.createElement('canvas');canvas.width=canvas.height=300;
    const ctx=canvas.getContext('2d'),img=ctx.createImageData(300,300);
    for(let i=0;i<img.data.length;i+=65536)crypto.getRandomValues(img.data.subarray(i,i+65536));
    ctx.putImageData(img,0,0);
    const text=['text','ترانزیستور 1 kΩ',5,5,220,40,0,true,false,1,false,0,false,0,defaultStyle.slice()];
    text[14][13]=key;
    const pic=['picture',canvas.toDataURL(),0,50,120,120,0,false,false,0,false,0,false];
    const label=['Parts bin',50,50,false,[text,pic],'Mine',0,'',false,2];
    const template=['الگو',50,50,true,[],'Mine',0,'',true,1];
    if(library.length){
      if(library.length!==2||library[0].doc[0]!==label[0]||!library[1].template||
         !(await vault('get','draft'))||!(await vault('get','font:'+key)))throw Error('Legacy profile changed');
    }else{
      await storage('put',{id:'saved',doc:label,template:false,time:2});
      await storage('put',{id:'template',doc:template,template:true,time:1});
      await vault('put',{key,name:'Imported',data},'font:'+key);
      const unsaved=clone(label);unsaved[0]='Draft';
      await vault('put',{doc:unsaved,docId:'saved'},'draft');
      localStorage.setItem('look','[2,true]');
      localStorage.setItem('prefs',JSON.stringify({night:true,fa:true,current:'M110'}));
      localStorage.setItem('guides','[false,true,false]');
      localStorage.setItem('updates.download','off');
    }
    await host('done',{ok:true,report:'Legacy OK'});
  }catch(e){await host('done',{ok:false,report:String(e)});}
}
