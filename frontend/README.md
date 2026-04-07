# Lusan POS Frontend

Sistema de Punto de Venta (POS) para Bolivia con integración SIAT de facturación electrónica.

## Tech Stack

- **React 19** + TypeScript
- **Vite** - Build tool
- **Tailwind CSS** - Styling
- **Zustand** - State management
- **React Query** - Server state
- **React Router** - Navigation
- **Axios** - HTTP client
- **Recharts** - Charts/reports

## Getting Started

```bash
# Install dependencies
npm install

# Development server
npm run dev

# Build for production
npm run build
```

## Project Structure

```
src/
├── api/           # API client and endpoints
├── components/    # Reusable UI components
├── hooks/         # Custom React hooks (useCart)
├── pages/         # Page components
├── store/         # Zustand state (auth)
└── types/         # TypeScript interfaces
```

## Features

- **Login** - Autenticación con JWT (admin/admin123, cajero1/cajero123)
- **POS** - Punto de venta con carrito de compras
- **Inventario** - Gestión de stock por categoría
- **Reportes** - Ventas diarias con gráficos
- **Facturación** - Integración SIAT para Bolivia

## Environment Variables

Create `.env` file:

```env
VITE_API_URL=/api
```

## Pages

| Route | Description |
|-------|-------------|
| `/login` | Login de usuarios |
| `/pos` | Punto de venta |
| `/inventory` | Inventario y stock |
| `/reports` | Reportes de ventas |
| `/invoices` | Facturas emitidas |

## Docker

```bash
# Development
docker build -f Dockerfile.dev -t lusan-pos:dev .
docker run -p 5173:5173 lusan-pos:dev

# Production
docker build -t lusan-pos:latest .
docker run -p 80:80 lusan-pos:latest
```