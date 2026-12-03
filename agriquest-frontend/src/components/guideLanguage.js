export function guideLanguage(question) {
  if (/in English|ఇంగ్లీష్‌లో|ఆంగ్లంలో/i.test(question)) return 'en';
  return /[\u0c00-\u0c7f]|in Telugu/i.test(question) ? 'te' : 'en';
}

const telugu = {
  'Open your profile':'మీ ప్రొఫైల్ తెరవండి',
  'Open the profile menu to find Dashboard.':'డాష్‌బోర్డ్‌ను చూడటానికి మీ ప్రొఫైల్ మెనూను తెరవండి.',
  'Open Dashboard':'డాష్‌బోర్డ్ తెరవండి','Open Farm Sim':'వర్చువల్ పొలం తెరవండి',
  'Select Dashboard to see your learning progress.':'మీ అభ్యాస పురోగతిని చూడటానికి డాష్‌బోర్డ్‌ను ఎంచుకోండి.',
  'Select Farm Sim to find harvesting in the crop workflow.':'పంట కోత దశను చూడటానికి వర్చువల్ పొలాన్ని తెరవండి.',
  'Use Farm Simulation in the profile menu or choose Open farm.':'ప్రొఫైల్ మెనూలో వర్చువల్ పొలాన్ని ఎంచుకోండి లేదా కింద ఉన్న బటన్‌ను నొక్కండి.',
  'Your learning progress':'మీ అభ్యాస పురోగతి',
  'This card shows your current level, total XP and progress toward the next level.':'ఇక్కడ మీ ప్రస్తుత స్థాయి, మొత్తం అనుభవ పాయింట్లు (XP), తదుపరి స్థాయికి మీ పురోగతి కనిపిస్తాయి.',
  'Open farm actions':'పొలం పనులను తెరవండి',
  'Select Actions to see the harvesting step for your crop.':'మీ పంట కోత దశను చూడటానికి “Actions” ట్యాబ్‌ను ఎంచుకోండి.',
  'Select a planted plot':'పంట ఉన్న మడిని ఎంచుకోండి',
  'Select a plot that already has a crop to see its harvest workflow.':'కోత దశను చూడటానికి ఇప్పటికే పంట ఉన్న మడిని ఎంచుకోండి.',
  "All plots are empty. The harvest option appears in a planted crop's workflow.":'అన్ని మడులూ ఖాళీగా ఉన్నాయి. పంట వేసిన తర్వాత దాని పనుల జాబితాలో కోత దశ కనిపిస్తుంది.',
  'Harvest is ready':'పంట కోతకు సిద్ధంగా ఉంది','Harvesting step':'పంట కోత దశ',
  'This is the harvest button for plot {plot}. Close the guide when you are ready to use it.':'{plot} మడిలో పంట కోయడానికి ఈ బటన్ వాడండి. కోతకు సిద్ధమైనప్పుడు సూచనను మూసివేయండి.',
  'This is the harvest stage for plot {plot}. The action button becomes available when the simulation allows this step.':'ఇది {plot} మడి పంట కోత దశ. ఈ దశకు చేరి అవసరమైన షరతులు నెరవేరినప్పుడు కోత బటన్ అందుబాటులోకి వస్తుంది.',
  'Open the crop selector':'పంటల జాబితాను తెరవండి','Choose your crop':'మీ పంటను ఎంచుకోండి',
  'Plant on an empty plot':'ఖాళీ మడిలో పంట వేయండి','Open the Actions panel':'పొలం పనుల జాబితాను తెరవండి',
  'Follow your crop workflow':'మీ పంటకు అవసరమైన పనులను చూడండి','Your farm is full':'మీ పొలంలో ఖాళీ మడులు లేవు',
  'Your crop is on the plot. Click Actions to see its first farming step.':'మీ మడికి పంటను కేటాయించారు. మొదటి పనిని చూడటానికి “Actions” నొక్కండి.',
  'This is the crop workflow. Follow the steps for this crop, including sowing or transplanting when it becomes available.':'ఇది మీ పంట పనుల జాబితా. చూపిన క్రమంలో పనులు చేయండి. విత్తే లేదా నాట్లు వేసే దశ వచ్చినప్పుడు ఆ పని చేయండి.',
  'Every plot already has a crop. You need an empty plot before you can plant another one.':'ప్రతి మడిలోనూ పంట ఉంది. మరో పంట వేయడానికి ఖాళీ మడి అవసరం.',
  'Click an empty plot to plant your chosen crop. The gold ring marks one available plot.':'మీరు ఎంచుకున్న పంటను వేయడానికి ఖాళీ మడిపై నొక్కండి. బంగారు రంగు వలయం ఒక ఖాళీ మడిని చూపిస్తుంది.',
  'Click Crops to open the crop choices.':'పంటల జాబితా కోసం “Crops” నొక్కండి.',
  'Click the crop you want to grow. The guide will then highlight the field.':'మీరు పెంచాలనుకున్న పంటపై నొక్కండి. తర్వాత పొలంలో ఎక్కడ నాటాలో చూపిస్తాను.',
  'AgriQuest guide':'అగ్రిక్వెస్ట్ మార్గదర్శి','Selected plot {plot}':'ఎంచుకున్న మడి: {plot}',
  'The gold ring marks plot {plot}.':'బంగారు రంగు వలయం {plot} మడిని చూపిస్తుంది.',
  'Open Actions to see the selected crop workflow. Harvest and irrigation become available at their respective steps.':'ఎంచుకున్న పంట పనులను చూడటానికి “Actions” తెరవండి. నీరు పెట్టడం, కోత కోయడం వాటి దశల్లో అందుబాటులోకి వస్తాయి.',
  'Use this button yourself to perform the current harvest step.':'ఈ దశలో పంట కోయడానికి ఈ బటన్ వాడండి.',
  'Use this button yourself to perform the current irrigation step.':'ఈ దశలో పంటకు నీరు పెట్టడానికి ఈ బటన్ వాడండి.',
  'Your current level, total XP and progress appear here.':'మీ ప్రస్తుత స్థాయి, మొత్తం అనుభవ పాయింట్లు (XP), మీ పురోగతి ఇక్కడ కనిపిస్తాయి.',
  'Open dashboard':'డాష్‌బోర్డ్ తెరవండి','Open farm':'పొలం తెరవండి','End guide':'సూచనలు ఆపండి','Done':'ముగించు',
  'Show me':'చూపించండి','Dismiss':'వద్దు','Start visual planting guide':'పంట వేసే విధానం చూపించండి',
};
export function guideText(lang,text,plot='') {
  return ((lang==='te' && telugu[text]) || text).replace('{plot}',plot);
}
