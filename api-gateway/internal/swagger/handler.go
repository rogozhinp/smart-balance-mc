package swagger

import (
	"encoding/json"
	"net/http"
	"os"
	"path/filepath"
	"strings"

	"github.com/go-chi/chi/v5"
)

type spec struct {
	Name string `json:"name"`
	URL  string `json:"url"`
}

func NewRouter(specsDir string) chi.Router {
	r := chi.NewRouter()

	r.Get("/specs", func(w http.ResponseWriter, _ *http.Request) {
		entries, err := os.ReadDir(specsDir)
		if err != nil {
			http.Error(w, "cannot read specs directory", http.StatusInternalServerError)
			return
		}
		var specs []spec
		for _, e := range entries {
			if e.IsDir() || !strings.HasSuffix(e.Name(), ".yaml") {
				continue
			}
			name := strings.TrimSuffix(e.Name(), ".yaml")
			specs = append(specs, spec{
				Name: name,
				URL:  "/swagger/specs/" + e.Name(),
			})
		}
		w.Header().Set("Content-Type", "application/json")
		json.NewEncoder(w).Encode(specs)
	})

	r.Get("/specs/{filename}", func(w http.ResponseWriter, r *http.Request) {
		filename := chi.URLParam(r, "filename")
		if strings.Contains(filename, "..") {
			http.Error(w, "forbidden", http.StatusForbidden)
			return
		}
		path := filepath.Join(specsDir, filename)
		w.Header().Set("Content-Type", "application/x-yaml")
		http.ServeFile(w, r, path)
	})

	r.Get("/", func(w http.ResponseWriter, r *http.Request) {
		http.Redirect(w, r, "/swagger/index.html", http.StatusMovedPermanently)
	})

	r.Get("/index.html", func(w http.ResponseWriter, _ *http.Request) {
		w.Header().Set("Content-Type", "text/html; charset=utf-8")
		w.Write([]byte(swaggerHTML))
	})

	return r
}

const swaggerHTML = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <title>Smart Balance — API Documentation</title>
  <link rel="stylesheet" href="https://unpkg.com/swagger-ui-dist@5/swagger-ui.css">
  <style>
    body { margin: 0; }
    #controls { padding: 12px 24px; background: #1b1b1b; display: flex; align-items: center; gap: 12px; }
    #controls label { color: #fff; font-family: sans-serif; font-size: 14px; }
    #controls select { padding: 6px 10px; font-size: 14px; border-radius: 4px; }
  </style>
</head>
<body>
  <div id="controls">
    <label for="spec-select">Service:</label>
    <select id="spec-select"></select>
  </div>
  <div id="swagger-ui"></div>
  <script src="https://unpkg.com/swagger-ui-dist@5/swagger-ui-bundle.js"></script>
  <script>
    fetch('/swagger/specs')
      .then(r => r.json())
      .then(specs => {
        const sel = document.getElementById('spec-select');
        specs.forEach(s => {
          const opt = document.createElement('option');
          opt.value = s.url;
          opt.textContent = s.name;
          sel.appendChild(opt);
        });
        const ui = SwaggerUIBundle({
          url: specs[0].url,
          dom_id: '#swagger-ui',
          presets: [SwaggerUIBundle.presets.apis, SwaggerUIBundle.SwaggerUIStandalonePreset],
          layout: 'BaseLayout'
        });
        sel.addEventListener('change', () => ui.specActions.updateUrl(sel.value));
      });
  </script>
</body>
</html>`
