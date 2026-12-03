const resources = [
  ['SOIL','Healthy soils','USDA Natural Resources Conservation Service','Explore how organic matter and soil management support a productive root zone.','https://www.nrcs.usda.gov/getting-assistance/other-topics/organic/nrcs-assistance-for-organic-farmers/healthy-soils'],
  ['IRRIGATION','How drip irrigation works','FAO irrigation training manual','Study emitters, wetted soil and the importance of regular maintenance.','https://www.fao.org/4/s8684E/s8684e07.htm'],
  ['CROP_SEASONS','Crop Calendar','Food and Agriculture Organization','Compare planting and harvest windows by country, crop and growing zone.','https://cropcalendar.apps.fao.org/'],
  ['ORGANIC','Introduction to organic practices','USDA Agricultural Marketing Service','Read examples of rotation, fertility management and preventive pest control in the US organic system.','https://www.ams.usda.gov/publications/content/fact-sheet-introduction-organic-practices'],
  ['PEST','Integrated pest management','Food and Agriculture Organization','Explore how prevention and monitoring inform pest-management decisions.','https://www.fao.org/pest-and-pesticide-management/ipm/integrated-pest-management/en/'],
  ['CLIMATE','Climate-smart agriculture sourcebook','Food and Agriculture Organization','Explore adaptation, productivity and emissions trade-offs in farming systems.','https://www.fao.org/sustainable-forest-management/toolbox/tools/tool-detail/en/c/411866/'],
];

export function LearningResources({category}) {
  return <section className="mt-6" aria-label="Further reading">
    <h2 className="mb-3">Further reading</h2>
    <div className="grid-3">{resources.filter(([cat])=>category==='ALL'||cat===category).map(([cat,title,source,description,url])=>
      <a key={cat} className="card topic-card" href={url} target="_blank" rel="noopener noreferrer">
        <small className="text-muted">{source}</small><h3>{title}</h3><p>{description}</p>
        <span className="text-green">Open resource ↗</span>
      </a>)}</div>
  </section>;
}
