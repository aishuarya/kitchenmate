async function request(path, options) {
  const res = await fetch(path, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  })
  if (!res.ok) {
    let message = `Request failed (${res.status})`
    try {
      const body = await res.json()
      if (body.error) message = body.error
    } catch {
      /* ignore non-JSON error bodies */
    }
    throw new Error(message)
  }
  return res.status === 204 ? null : res.json()
}

export const getStatus = () => request('/api/status')

export const suggestRecipes = (ingredients, dietary) =>
  request('/api/recipes/suggest', {
    method: 'POST',
    body: JSON.stringify({ ingredients, dietary: dietary || null, count: 2 }),
  })

export const detectIngredients = (base64) =>
  request('/api/ingredients/from-photo', {
    method: 'POST',
    body: JSON.stringify({ image: base64, mediaType: 'image/jpeg' }),
  })

export const listSaved = () => request('/api/recipes')

export const saveRecipe = (recipe) =>
  request('/api/recipes', { method: 'POST', body: JSON.stringify(recipe) })

export const deleteSaved = (id) => request(`/api/recipes/${id}`, { method: 'DELETE' })
