import { LearningResources } from './LearningResources';
import { useTutorPage } from '../context/tutor';
import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { learningAPI } from '../api';

const CATEGORIES = ['ALL', 'SOIL', 'IRRIGATION', 'CROP_SEASONS', 'ORGANIC', 'PEST', 'CLIMATE'];
const CAT_LABELS = {
  ALL: 'All', SOIL: 'Soil', IRRIGATION: 'Irrigation',
  CROP_SEASONS: 'Seasons', ORGANIC: 'Organic', PEST: 'Pest Control', CLIMATE: 'Climate'
};

export default function LearnPage() {
  const [topics, setTopics] = useState([]);
  const [category, setCategory] = useState('ALL');
  const [loading, setLoading] = useState(true);

  const [failed, setFailed] = useState(false);
  const [retry, setRetry] = useState(0);
  useTutorPage(() => ({ activity: { category, loading, visibleCount: topics.length } }));
  useEffect(() => {
    let current=true;
    setLoading(true); setFailed(false);
    learningAPI.getTopics(category === 'ALL' ? null : category)
      .then(r => current && setTopics(r.data))
      .catch(() => { if (current) { setFailed(true); setTopics([]); } })
      .finally(() => current && setLoading(false));
    return ()=>{current=false;};
  }, [category, retry]);

  return (
    <div className="page">
      <div className="container">
        <div className="learn-header">
          <div className="section-label">Learning Hub</div>
          <h1 className="learn-header__title">Agricultural Knowledge Base</h1>
          <p className="text-muted">Master every aspect of modern farming — at your own pace.</p>
        </div>

        {/* Category filter */}
        <div className="learn-filters">
          {CATEGORIES.map(c => (
            <button
              key={c}
              onClick={() => setCategory(c)}
              className={`btn btn-sm ${category === c ? 'btn-primary' : 'btn-outline'}`}
            >
              {CAT_LABELS[c]}
            </button>
          ))}
        </div>

        {loading ? (
          <div className="spinner" />
        ) : failed ? (
          <div role="alert">
            Lessons could not be loaded.{' '}
            <button className="btn btn-outline btn-sm" onClick={() => setRetry(value => value + 1)}>Try again</button>
          </div>
        ) : topics.length > 0 && (
          <div className="grid-3">
            {topics.map(t => (
              <Link key={t.id} to={`/learn/${t.id}`} className="card topic-card" style={{ textDecoration: 'none' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: 'var(--space-3)' }}>
                  <span className={`topic-difficulty ${t.difficulty?.toLowerCase()}`}>{t.difficulty}</span>
                  <span className="badge badge-green">{CAT_LABELS[t.category]}</span>
                </div>
                <h4 style={{ marginBottom: 'var(--space-2)', fontFamily: 'var(--font-heading)' }}>{t.title}</h4>
                <p className="text-muted" style={{ fontSize: '0.85rem', lineHeight: 1.6 }}>
                  {t.description?.substring(0, 100)}...
                </p>
                <div className="btn btn-outline btn-sm mt-4" style={{ display: 'inline-block' }}>
                  Read & Quiz →
                </div>
              </Link>
            ))}
          </div>
        )}
        <LearningResources category={category}/>
      </div>
    </div>
  );
}
