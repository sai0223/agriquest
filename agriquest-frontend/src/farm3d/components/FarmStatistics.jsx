/* ═══════════════════════════════════════════════════════════════
   FarmStatistics — Live farm-wide statistics dashboard
   ═══════════════════════════════════════════════════════════════ */
import React from 'react';
import { useFarmStats } from '../simulation/farmState.jsx';

function StatCard({ label, value, color, suffix = '' }) {
  return (
    <div className="farm3d-stat-card">
      <div className="farm3d-stat-card__data">
        <div className="farm3d-stat-card__value" style={{ color }}>{value}{suffix}</div>
        <div className="farm3d-stat-card__label">{label}</div>
      </div>
    </div>
  );
}

export default function FarmStatistics() {
  const stats = useFarmStats();

  return (
    <div className="farm3d-statistics">
      <div className="farm3d-panel-header">
        <h3 className="farm3d-panel-title">Farm Stats</h3>
      </div>

      <div className="farm3d-stat-grid">
        <StatCard
          label="Total Plots"
          value={stats.totalPlots}
          color="#90caf9"
        />
        <StatCard
          label="Planted"
          value={stats.plantedPlots}
          color="#66bb6a"
        />
        <StatCard
          label="Healthy"
          value={stats.healthyCrops}
          color="#4caf50"
        />
        <StatCard
          label="Avg Moisture"
          value={stats.avgMoisture}
          color="#42a5f5"
          suffix="%"
        />
        <StatCard
          label="Soil Quality"
          value={stats.qualityLabel.label}
          color={stats.qualityLabel.color}
        />
        <StatCard
          label="Expected Yield"
          value={stats.expectedYield}
          color="#ffa726"
        />
        <StatCard
          label="Harvest Ready"
          value={stats.harvestReady}
          color="#ffd54f"
        />
        <StatCard
          label="Total Harvested"
          value={stats.totalHarvested}
          color="#ab47bc"
        />
        <StatCard
          label="Farm Profit"
          value={`$${stats.totalProfit}`}
          color="#66bb6a"
        />
      </div>
    </div>
  );
}
