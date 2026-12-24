const load = (k,d)=>{try{return JSON.parse(localStorage.getItem('apex-'+k))??d}catch{return d}};

const save = (k,v)=>localStorage.setItem('apex-'+k,JSON.stringify(v));

let cars = load('cars',raw.map((r,i)=>({id:i+1,brand:r[0],name:r[1],sub:r[2],price:r[3],power:r[4],stock:3,active:true})));

let fav = load('fav',[]);

let cmp = load('cmp',[]);

let cart = load('cart',{});

let orders = load('orders',[]);

let appointments = load('appointments',[]);

let filters = {q:'',brand:'',cat:'',sub:'',power:'',max:'',sort:''};

let garageTab = '收藏';

let adminTab = '库存';

let view = 0;

const get = id=>cars.find(c=>c.id===+id);

function persist() {
  for(let [k,v] of Object.entries({cars,fav,cmp,cart,orders,appointments}))save(k,v);
  counts();
}
