# Frontend Demo

This is a small static UI for exercising the backend through the gateway.

Run the backend stack from the project root first:

```powershell
powershell -ExecutionPolicy Bypass -File .\run-docker-java17.ps1
```

Then start the frontend server from this folder:

```powershell
powershell -ExecutionPolicy Bypass -File .\start-frontend.ps1
```

Open `http://localhost:4173`.

By default the UI talks to `http://localhost:8080` and lets you:

- switch between `tenant1` and `tenant2`
- create users, products, and orders through the gateway
- confirm that each tenant only sees its own records
