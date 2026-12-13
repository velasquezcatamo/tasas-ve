# Tasas VE

Aplicación Android sencilla y limpia para consultar el precio del **Dólar BCV**, **Dólar Paralelo** y **Euro BCV** en Venezuela, con calculadora bidireccional instantánea a **Bolívares (VES)**.

## Características

- **Tasas en tiempo real:** Consulta `ve.dolarapi.com` (con respaldo automático) para mostrar:
  - Dólar BCV (Oficial)
  - Dólar Paralelo (Mercado) + brecha porcentual
  - Euro BCV (Oficial) + referencia Euro paralelo
- **Calculadora bidireccional en Bolívares:** Escribe en divisa (`$` / `€`) o en Bolívares (`Bs.`) y convierte al instante.
- **Comparativa rápida:** Visualiza el equivalente del monto ingresado en las tres tasas al mismo tiempo.
- **Copiado rápido:** Copia cualquier tasa o resultado en Bolívares con un toque.
- **Modo offline (caché local):** Guarda las últimas tasas consultadas para que la app funcione incluso sin conexión.
- **Tema claro y oscuro automático** (Material 3).

---

## Cómo compilar el APK en la nube (gratis, sin instalar Android SDK)

Este proyecto incluye un flujo automático de **GitHub Actions** en [build-apk.yml](.github/workflows/build-apk.yml).

1. **Crea un repositorio nuevo en GitHub** (público o privado).
2. **Sube este proyecto** desde la carpeta `tasas-ve`:
   ```bash
   git add .
   git commit -m "App inicial Tasas VE"
   git branch -M main
   git remote add origin https://github.com/TU_USUARIO/tasas-ve.git
   git push -u origin main
   ```
3. En GitHub, entra a la pestaña **Actions** → selecciona el flujo **Build Tasas VE APK** (tarda ~2-3 minutos).
4. Cuando termine en verde, baja hasta la sección **Artifacts** y descarga **`TasasVE-APK`**.
5. Descomprime el `.zip` e instala **`TasasVE-release.apk`** en tu teléfono Android.
