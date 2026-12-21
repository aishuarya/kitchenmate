import { useEffect, useState } from 'react'

const cache = new Map()

async function fetchJson(url) {
  const res = await fetch(url)
  if (!res.ok) throw new Error(String(res.status))
  return res.json()
}

/** TheMealDB: free, no key. Good hit rate for common dishes. */
async function fromMealDb(query) {
  const data = await fetchJson(
    `https://www.themealdb.com/api/json/v1/1/search.php?s=${encodeURIComponent(query)}`,
  )
  const thumb = data.meals?.[0]?.strMealThumb
  return thumb ? `${thumb}/preview` : null
}

/** Wikipedia: free, no key. Fallback for dishes TheMealDB doesn't know. */
async function fromWikipedia(query) {
  const url =
    'https://en.wikipedia.org/w/api.php?action=query&format=json&origin=*' +
    '&generator=search&gsrlimit=1&prop=pageimages&piprop=thumbnail&pithumbsize=600' +
    `&gsrsearch=${encodeURIComponent(`${query} dish`)}`
  const data = await fetchJson(url)
  const page = Object.values(data.query?.pages ?? {})[0]
  return page?.thumbnail?.source ?? null
}

export function findRecipeImage(query) {
  const key = query.trim().toLowerCase()
  if (!key) return Promise.resolve(null)
  if (!cache.has(key)) {
    cache.set(
      key,
      (async () => {
        for (const source of [fromMealDb, fromWikipedia]) {
          try {
            const url = await source(key)
            if (url) return url
          } catch {
            /* try the next source */
          }
        }
        return null
      })(),
    )
  }
  return cache.get(key)
}

export function useRecipeImage(query) {
  const [state, setState] = useState({ url: null, loading: true })

  useEffect(() => {
    let cancelled = false
    setState({ url: null, loading: true })
    findRecipeImage(query).then((url) => {
      if (!cancelled) setState({ url, loading: false })
    })
    return () => {
      cancelled = true
    }
  }, [query])

  return state
}
