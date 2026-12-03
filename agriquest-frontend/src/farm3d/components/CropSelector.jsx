/* ═══════════════════════════════════════════════════════════════
   CropSelector — Crop cards with farming method, irrigation, difficulty
   ═══════════════════════════════════════════════════════════════ */
import React, { useState } from 'react';
import { CROPS } from '../data/cropData.js';
import { useFarmState } from '../simulation/farmState.jsx';

export default function CropSelector() {
  const { state, actions } = useFarmState();
  const [expandedCropId, setExpandedCropId] = useState(null);

  const handleSelect = (cropId) => {
    setExpandedCropId(currentId => currentId === cropId ? null : cropId);
    if (state.selectedCropId === cropId) {
      actions.selectCrop(null);
    } else {
      actions.selectCrop(cropId);
    }
  };

  return (
    <div className="farm3d-crop-selector">
      <div className="farm3d-panel-header">
        <h3 className="farm3d-panel-title">Crops</h3>
      </div>

      {state.plantingMode && (
        <div className="farm3d-planting-banner">
          <span>Click an empty plot to plant</span>
        </div>
      )}

      <div className="farm3d-crop-list" data-guide="crop-choices">
        {CROPS.map(crop => {
          const isSelected = state.selectedCropId === crop.id;
          const isExpanded = expandedCropId === crop.id;
          return (
            <div
              key={crop.id}
              className={`farm3d-crop-card${isSelected ? ' selected' : ''}${isExpanded ? ' expanded' : ''}`}
            >
              <button
                className="farm3d-crop-card__summary"
                onClick={() => handleSelect(crop.id)}
                aria-expanded={isExpanded}
              >
                <span className="farm3d-crop-card__icon">{crop.icon}</span>
                <span className="farm3d-crop-card__name">{crop.name}</span>
                {isSelected && <span className="farm3d-crop-card__check">✓</span>}
              </button>

              <div className="farm3d-crop-card__details">
                <div className="farm3d-crop-card__details-inner">
                  <div className="farm3d-crop-card__info">
                    <div className="farm3d-crop-card__desc">{crop.description}</div>

                    <div className="farm3d-crop-card__method">
                      <span
                        className="farm3d-crop-card__irrigation-badge"
                        style={{ borderColor: crop.irrigationType?.color, color: crop.irrigationType?.color }}
                      >
                        {crop.irrigationType?.label}
                      </span>
                    </div>

                    <div className="farm3d-crop-card__meta">
                      <span className="farm3d-crop-card__tag">₹{crop.basePrice}</span>
                      <span className="farm3d-crop-card__tag">{crop.waterNeeds}</span>
                      <span className="farm3d-crop-card__tag">{crop.farmingSteps?.length} steps</span>
                    </div>

                    <div className="farm3d-crop-card__difficulty">
                      <span className="farm3d-crop-card__difficulty-label" style={{ color: crop.difficulty?.color }}>
                        {crop.difficulty?.label}
                      </span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
