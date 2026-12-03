/* ═══════════════════════════════════════════════════════════════
   VirtualFarmPage — 3D Interactive Farm Simulation
   With realistic crop-specific farming workflows
   ═══════════════════════════════════════════════════════════════ */
import React, { useState, useEffect } from 'react';
import { useTutorPage } from '../context/tutor';
import { FarmStateProvider, useFarmState } from '../farm3d/simulation/farmState.jsx';
import { useGrowthSimulation } from '../farm3d/simulation/cropGrowth.js';
import FarmScene from '../farm3d/components/FarmScene.jsx';
import CropSelector from '../farm3d/components/CropSelector.jsx';
import FarmControls from '../farm3d/components/FarmControls.jsx';
import PlotInfo from '../farm3d/components/PlotInfo.jsx';
import FarmStatistics from '../farm3d/components/FarmStatistics.jsx';
import { getCropById } from '../farm3d/data/cropData.js';
import { useAuth } from '../context/AuthContext';

/* ─── Notification Toast ──────────────────────────────────── */
function NotificationToasts() {
  const { state, actions } = useFarmState();
  const [visible, setVisible] = useState([]);

  useEffect(() => {
    if (state.notifications.length > 0) {
      setVisible(state.notifications.slice(-3));
    }
  }, [state.notifications]);

  useEffect(() => {
    if (visible.length === 0) return;
    const timer = setTimeout(() => {
      setVisible([]);
    }, 3000);
    return () => clearTimeout(timer);
  }, [visible]);

  if (visible.length === 0) return null;

  return (
    <div className="farm3d-toasts">
      {visible.map(n => (
        <div key={n.id} className={`farm3d-toast farm3d-toast--${n.type}`}>
          <span>{n.message}</span>
          <button onClick={() => actions.dismissNotification(n.id)}>✕</button>
        </div>
      ))}
    </div>
  );
}

/* ─── Left Sidebar (Crops + Controls) ─────────────────────── */
function LeftPanel() {
  const [activeTab, setActiveTab] = useState('crops');
  useTutorPage(() => ({ activity: { panel: activeTab } }));

  return (
    <div className="farm3d-sidebar farm3d-sidebar--left">
      <div className="farm3d-sidebar__tabs">
        <button
          className={`farm3d-sidebar__tab${activeTab === 'crops' ? ' active' : ''}`}
          data-guide="crops" onClick={() => setActiveTab('crops')}
          aria-expanded={activeTab === 'crops'}
        >
          Crops
        </button>
        <button
          className={`farm3d-sidebar__tab${activeTab === 'actions' ? ' active' : ''}`}
          data-guide="actions" onClick={() => setActiveTab('actions')}
          aria-expanded={activeTab === 'actions'}
        >
          Actions
        </button>
      </div>

      <div className="farm3d-sidebar__content">
        <div className={`farm3d-sidebar__panel${activeTab === 'crops' ? ' active' : ''}`}>
          <div className="farm3d-sidebar__panel-inner">
            <CropSelector />
          </div>
        </div>
        <div className={`farm3d-sidebar__panel${activeTab === 'actions' ? ' active' : ''}`}>
          <div className="farm3d-sidebar__panel-inner">
            <FarmControls />
          </div>
        </div>
      </div>
    </div>
  );
}

/* ─── Right Sidebar (Plot Info + Stats) ───────────────────── */
function RightPanel() {
  return (
    <div className="farm3d-sidebar farm3d-sidebar--right">
      <div className="farm3d-sidebar__scroll">
        <PlotInfo />
        <FarmStatistics />
      </div>
    </div>
  );
}

/* ─── Inner Farm Layout (needs state context) ─────────────── */
function FarmLayout() {
  useGrowthSimulation();

  return (
    <div className="farm3d-studio">
      <LeftPanel />

      <div className="farm3d-center" data-guide="field">
        {/* Toolbar */}
        <Toolbar />

        {/* 3D Scene */}
        <FarmScene />

        {/* Bottom Status Bar */}
        <BottomBar />
      </div>

      <RightPanel />

      <NotificationToasts />
    </div>
  );
}

/* ─── Toolbar with borewell indicator ─────────────────────── */
function Toolbar() {
  const { state, actions, workspaceStatus, retrySave } = useFarmState();

  return (
    <div className="farm3d-toolbar">
      <div className="farm3d-toolbar__left">
        <span className="farm3d-toolbar__title">🌾 Virtual Farm</span>
        <span className="farm3d-toolbar__badge">Realistic Simulation</span>
      </div>
      <div className="farm3d-toolbar__right">
        <span role="status" aria-live="polite">
          {workspaceStatus === 'pending'
            ? 'Changes pending...'
            : workspaceStatus === 'saving'
              ? 'Saving farm...'
              : workspaceStatus === 'save-error'
                ? 'Save failed'
                : 'Farm saved'}
        </span>
        {workspaceStatus === 'save-error' && (
          <button className="btn btn-outline btn-sm" onClick={retrySave}>Retry save</button>
        )}
        {/* Borewell status indicator */}
        <div
          className={`farm3d-toolbar__borewell ${state.borewellActive ? 'active' : ''}`}
          onClick={() => actions.toggleBorewell()}
          title="Toggle Borewell"
        >
          <span>🚰</span>
          <span>{state.borewellActive ? 'ON' : 'OFF'}</span>
        </div>

        {state.farmerState.isMoving || state.farmerState.isPerformingAction ? (
          <span className="farm3d-toolbar__hint farm3d-toolbar__hint--farmer">
            🚶 Farmer {state.farmerState.isMoving ? 'walking' : 'working'}...
          </span>
        ) : (
          <span className="farm3d-toolbar__hint">🖱️ Orbit · 🔍 Zoom · ✋ Pan</span>
        )}
      </div>
    </div>
  );
}

/* ─── Bottom Status Bar ───────────────────────────────────── */
function BottomBar() {
  const { state } = useFarmState();
  const selectedPlot = state.selectedPlotId ? state.plots[state.selectedPlotId] : null;
  const crop = selectedPlot?.cropId ? getCropById(selectedPlot.cropId) : null;

  return (
    <div className="farm3d-bottom-bar">
      <span className="farm3d-bottom-bar__item">
        Plots: <strong>{Object.values(state.plots).filter(p => p.cropId).length}/{Object.keys(state.plots).length}</strong>
      </span>
      {selectedPlot && (
        <span className="farm3d-bottom-bar__item">
          <strong className="text-green">{selectedPlot.id}</strong>
        </span>
      )}
      {crop && (
        <span className="farm3d-bottom-bar__item">
          <strong className="text-amber">{crop.name}</strong>
          <span style={{ marginLeft: 4, fontSize: '0.7rem', opacity: 0.7 }}>
            Step {selectedPlot.farmingStepIndex + 1}/{crop.farmingSteps.length}
          </span>
        </span>
      )}
      <span className="farm3d-bottom-bar__item">
        Borewell <strong className={state.borewellActive ? 'text-sky' : 'text-danger'}>{state.borewellActive ? 'ON' : 'OFF'}</strong>
      </span>
      <span className="farm3d-bottom-bar__item">
        Speed <strong>{state.growthSpeed}x</strong>
      </span>
      <span className="farm3d-bottom-bar__item">
        Profit <strong className="text-green">₹{state.totalProfit}</strong>
      </span>
    </div>
  );
}

/* ─── Exported Page Component ─────────────────────────────── */
export default function VirtualFarmPage() {
  const { user } = useAuth();

  return (
    <FarmStateProvider key={user.id}>
      <FarmLayout />
    </FarmStateProvider>
  );
}
