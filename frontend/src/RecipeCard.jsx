import { useState } from 'react'
import { useRecipeImage } from './recipeImage.js'

function RecipeImage({ recipe }) {
  const query = recipe.imageQuery || recipe.title || ''
  const { url, loading } = useRecipeImage(query)
  const [broken, setBroken] = useState(false)

  if (url && !broken) {
    return (
      <div className="card-image">
        <img src={url} alt={recipe.title} loading="lazy" onError={() => setBroken(true)} />
        <span className="photo-note">Illustrative photo</span>
      </div>
    )
  }
  return (
    <div className={`card-image placeholder${loading ? ' loading' : ''}`} aria-hidden="true">
      <span>🍽</span>
    </div>
  )
}

export default function RecipeCard({ recipe, onSave, onDelete }) {
  const total = (recipe.prepMinutes || 0) + (recipe.cookMinutes || 0)
  const missing = recipe.missingIngredients || []

  return (
    <article className="card">
      <RecipeImage recipe={recipe} />
      <div className="card-body">
        <h2>{recipe.title}</h2>
        {recipe.description && <p className="desc">{recipe.description}</p>}
        <p className="meta">
          {total > 0 && <span>⏱ {total} min</span>}
          {recipe.servings && <span>🍽 serves {recipe.servings}</span>}
        </p>

        {missing.length > 0 ? (
          <p className="missing">You'd also need: {missing.join(', ')}</p>
        ) : (
          <p className="ready">You have everything you need ✓</p>
        )}

        <details>
          <summary>Ingredients &amp; steps</summary>
          <h3>Ingredients</h3>
          <ul>
            {(recipe.ingredients || []).map((item, i) => (
              <li key={i}>{item}</li>
            ))}
          </ul>
          <h3>Steps</h3>
          <ol>
            {(recipe.steps || []).map((step, i) => (
              <li key={i}>{step}</li>
            ))}
          </ol>
        </details>

        <div className="actions">
          {onSave && <button onClick={onSave}>Save</button>}
          {onDelete && <button className="danger" onClick={onDelete}>Delete</button>}
        </div>
      </div>
    </article>
  )
}
