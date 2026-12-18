// 正式视频放在本文件夹的 videos 下，填写相对路径。当前均为空，供界面确认。
window.EXHIBIT = {
  groups: [
    {id:'stem',name:'干细胞',en:'STEM CELLS',tag:'生命更新',intro:'探索细胞自我更新与分化的生命潜能。',topics:[
      {id:'foundation',name:'干细胞基础',en:'FOUNDATION',videos:[{title:'认识干细胞',src:''},{title:'干细胞的种类',src:''}]},
      {id:'msc',name:'间充质干细胞',en:'MESENCHYMAL',videos:[{title:'间充质干细胞概览',src:''}]},
      {id:'hsc',name:'造血干细胞',en:'HEMATOPOIETIC',videos:[{title:'认识造血干细胞',src:''}]},
      {id:'ips',name:'诱导多能干细胞',en:'iPS CELLS',videos:[{title:'认识 iPS 细胞',src:''}]}
    ]},
    {id:'immune',name:'免疫细胞',en:'IMMUNE CELLS',tag:'身体防线',intro:'走近人体防御系统，认识免疫细胞的协同工作。',topics:[
      {id:'overview',name:'免疫系统',en:'IMMUNE SYSTEM',videos:[{title:'免疫系统入门',src:''}]},
      {id:'nk',name:'NK 细胞',en:'NATURAL KILLER',videos:[{title:'认识 NK 细胞',src:''},{title:'NK 细胞如何工作',src:''}]},
      {id:'t',name:'T 细胞',en:'T CELLS',videos:[{title:'认识 T 细胞',src:''}]},
      {id:'cik',name:'CIK 细胞',en:'CIK CELLS',videos:[{title:'认识 CIK 细胞',src:''}]},
      {id:'cart',name:'CAR-T 细胞',en:'CAR-T CELLS',videos:[{title:'认识 CAR-T 细胞',src:''}]}
    ]},
    {id:'vesicle',name:'细胞外囊泡',en:'EXTRACELLULAR VESICLES',tag:'细胞信使',intro:'了解细胞之间传递信息的微小囊泡。',topics:[
      {id:'basics',name:'囊泡基础',en:'VESICLE BASICS',videos:[{title:'什么是细胞外囊泡',src:''}]},
      {id:'communication',name:'细胞间通讯',en:'CELL COMMUNICATION',videos:[{title:'细胞外囊泡与信息传递',src:''}]}
    ]},
    {id:'gene',name:'基因',en:'GENETICS',tag:'生命密码',intro:'从 DNA 到遗传信息，认识生命的基本语言。',topics:[
      {id:'dna',name:'DNA 与基因',en:'DNA & GENES',videos:[{title:'认识 DNA 与基因',src:''}]},
      {id:'expression',name:'基因表达',en:'GENE EXPRESSION',videos:[{title:'基因如何发挥作用',src:''}]}
    ]},
    {id:'storage',name:'细胞储存',en:'CELL PRESERVATION',tag:'生命留存',intro:'了解细胞采集、处理与低温储存的基本流程。',topics:[
      {id:'process',name:'储存流程',en:'PRESERVATION PROCESS',videos:[{title:'细胞储存流程',src:''}]},
      {id:'technology',name:'低温储存',en:'CRYOPRESERVATION',videos:[{title:'低温储存技术',src:''}]}
    ]}
  ],
  // 首页轮播视频：按列表顺序循环。src 空时可在预览页面临时选择本机视频。
  homePlaylist:[
    {title:'展厅导览',subtitle:'从细胞开启探索',src:''},
    {title:'细胞世界',subtitle:'走近生命的微观尺度',src:''},
    {title:'生命科学',subtitle:'探索前沿研究',src:''},
    {title:'干细胞专题',subtitle:'细胞更新与分化',src:''},
    {title:'免疫细胞专题',subtitle:'人体的防御网络',src:''},
    {title:'细胞与基因',subtitle:'发现微观世界',src:''}
  ]
};

