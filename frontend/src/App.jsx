import { useEffect, useRef, useState } from 'react'
import { deleteSaved, detectIngredients, getStatus, listSaved, saveRecipe, suggestRecipes } from './api.js'
import { fileToJpeg } from './image.js'
import RecipeCard from './RecipeCard.jsx'

export default function App() {
  const [tab, setTab] = useState('suggest')
  const [status, setStatus] = useState(null)
  const [ingredients, setIngredients] = useState([])
  const [draft, setDraft] = useState('')
  const [dietary, setDietary] = useState('')
  const [photos, setPhotos] = useState([])
  const [scanning, setScanning] = useState('')
  const [dragging, setDragging] = useState(false)
  const [results, setResults] = useState([])
  const [saved, setSaved] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const fileInput = useRef(null)

  useEffect(() => {
    getStatus().then(setStatus).catch(() => setStatus(null))
    refreshSaved()
  }, [])

  function refreshSaved() {
    listSaved().then(setSaved).catch(() => {})
  }

  function mergeIngredients(items) {
    setIngredients((prev) => [...new Set([...prev, ...items])])
  }

  function addIngredients(text) {
    const items = text
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean)
    if (items.length === 0) return
    mergeIngredients(items)
    setDraft('')
  }

  function onKeyDown(e) {
    if (e.key === 'Enter' || e.key === ',') {
      e.preventDefault()
      addIngredients(draft)
    } else if (e.key === 'Backspace' && !draft && ingredients.length) {
      setIngredients((prev) => prev.slice(0, -1))
    }
  }

  async function scanFiles(fileList) {
    const files = [...fileList].filter((f) => f.type.startsWith('image/') || f.name.match(/\.(heic|heif)$/i))
    if (files.length === 0) {
      setError('Please choose an image file.')
      return
    }
    setError('')
    for (let i = 0; i < files.length; i++) {
      setScanning(files.length > 1 ? `Reading photo ${i + 1} of ${files.length}…` : 'Reading your photo…')
      try {
        const { dataUrl, base64 } = await fileToJpeg(files[i])
        const { ingredients: found } = await detectIngredients(base64)
        setPhotos((prev) => [...prev, { id: crypto.randomUUID(), dataUrl, count: found.length }])
        mergeIngredients(found)
        if (found.length === 0) setError("I couldn't spot any food in that photo. Try a closer, brighter shot.")
      } catch (e) {
        setError(e.message)
        break
      }
    }
    setScanning('')
    if (fileInput.current) fileInput.current.value = ''
  }

  function onDrop(e) {
    e.preventDefault()
    setDragging(false)
    if (!scanning && e.dataTransfer.files.length) scanFiles(e.dataTransfer.files)
  }

  async function onSuggest() {
    const pending = draft.trim() ? [...new Set([...ingredients, draft.trim()])] : ingredients
    if (pending.length === 0) {
      setError('Add a photo or at least one ingredient first.')
      return
    }
    setIngredients(pending)
    setDraft('')
    setError('')
    setLoading(true)
    try {
      setResults(await suggestRecipes(pending, dietary.trim()))
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  async function onSave(recipe) {
    try {
      await saveRecipe(recipe)
      refreshSaved()
    } catch (e) {
      setError(e.message)
    }
  }

  async function onDelete(id) {
    await deleteSaved(id)
    refreshSaved()
  }

  function clearAll() {
    setIngredients([])
    setPhotos([])
    setResults([])
    setError('')
  }

  return (
    <div className="app">
      <header>
        <h1>🍳 KitchenMate</h1>
        <p className="tagline">Snap what's in your kitchen. I'll tell you what's for dinner.</p>
        <nav>
          <button className={tab === 'suggest' ? 'active' : ''} onClick={() => setTab('suggest')}>
            Find recipes
          </button>
          <button className={tab === 'saved' ? 'active' : ''} onClick={() => setTab('saved')}>
            Saved ({saved.length})
          </button>
        </nav>
      </header>

      {status && !status.configured && (
        <div className="banner">
          No API key is set for <strong>{status.provider}</strong>. Add <code>LLM_API_KEY</code> to your{' '}
          <code>.env</code> file and run <code>docker compose up -d</code> again.
        </div>
      )}
      {error && (
        <div className="banner error" role="alert">
          {error}
        </div>
      )}

      {tab === 'suggest' && (
        <main>
          <div className="panel">
            <div
              className={`dropzone${dragging ? ' dragging' : ''}${scanning ? ' busy' : ''}`}
              onDragOver={(e) => {
                e.preventDefault()
                setDragging(true)
              }}
              onDragLeave={() => setDragging(false)}
              onDrop={onDrop}
            >
              <input
                ref={fileInput}
                type="file"
                accept="image/*"
                multiple
                hidden
                onChange={(e) => e.target.files.length && scanFiles(e.target.files)}
              />
              <div className="dz-icon">{scanning ? '🔍' : '📷'}</div>
              <div className="dz-text">
                {scanning ? (
                  <strong>{scanning}</strong>
                ) : (
                  <>
                    <strong>Add a photo of your fridge or pantry</strong>
                    <span>Drop images here or choose one. On a phone you can take a new photo.</span>
                  </>
                )}
              </div>
              <button className="primary" onClick={() => fileInput.current?.click()} disabled={!!scanning}>
                {scanning ? 'Scanning…' : 'Choose photo'}
              </button>
            </div>

            {photos.length > 0 && (
              <div className="thumbs">
                {photos.map((p) => (
                  <figure key={p.id}>
                    <img src={p.dataUrl} alt="Uploaded kitchen photo" />
                    <figcaption>{p.count} found</figcaption>
                  </figure>
                ))}
              </div>
            )}

            <label htmlFor="ingredient-input">Ingredients {ingredients.length > 0 && `(${ingredients.length})`}</label>
            <div className="chips">
              {ingredients.map((item) => (
                <span className="chip" key={item}>
                  {item}
                  <button
                    aria-label={`Remove ${item}`}
                    onClick={() => setIngredients(ingredients.filter((i) => i !== item))}
                  >
                    ×
                  </button>
                </span>
              ))}
              <input
                id="ingredient-input"
                value={draft}
                onChange={(e) => setDraft(e.target.value)}
                onKeyDown={onKeyDown}
                onBlur={() => addIngredients(draft)}
                placeholder={
                  ingredients.length ? 'Add more…' : 'Or type them: eggs, spinach, feta  (press Enter)'
                }
              />
            </div>
            {photos.length > 0 && <p className="hint">Check the list: remove anything I got wrong, or add what I missed.</p>}

            <label htmlFor="dietary">Dietary needs (optional)</label>
            <input
              id="dietary"
              className="text"
              value={dietary}
              onChange={(e) => setDietary(e.target.value)}
              placeholder="vegetarian, gluten-free, no nuts…"
            />
            <div className="row">
              <button className="primary" onClick={onSuggest} disabled={loading || !!scanning}>
                {loading ? 'Thinking…' : 'Suggest recipes'}
              </button>
              {(ingredients.length > 0 || photos.length > 0) && (
                <button className="link" onClick={clearAll}>
                  Clear
                </button>
              )}
            </div>
          </div>

          <div className="grid">
            {loading && [0, 1].map((i) => <div key={i} className="card skeleton" aria-hidden="true" />)}
            {!loading && results.map((recipe, i) => <RecipeCard key={i} recipe={recipe} onSave={() => onSave(recipe)} />)}
          </div>
        </main>
      )}

      {tab === 'saved' && (
        <main>
          {saved.length === 0 && <p className="empty">Nothing saved yet. Save a recipe you like and it will show up here.</p>}
          <div className="grid">
            {saved.map((item) => (
              <RecipeCard key={item.id} recipe={item.recipe} onDelete={() => onDelete(item.id)} />
            ))}
          </div>
        </main>
      )}
    </div>
  )
}
