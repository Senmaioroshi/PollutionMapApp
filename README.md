<img width="576" height="1280" alt="image" src="https://github.com/user-attachments/assets/13f30acb-9cc0-4709-800b-53032bd9c518" />

# Карта загрязнения воздуха

Android-приложение на Java для просмотра карты, поиска адресов и качества воздуха.

## Возможности

- карта OpenStreetMap без Google Maps API;
- поиск адресов;
- просмотр загрязнения воздуха;
- добавление маркеров на карту;
- сохранение маркеров в SQLite;
- список сохранённых мест;
- удаление маркеров.

## Технологии

- Java
- XML
- osmdroid
- SQLite
- OpenStreetMap
- Nominatim
- Open-Meteo Air Quality API

## Основные файлы

- `MainActivity.java` — карта, поиск, загрязнение, маркеры;
- `MarkerListActivity.java` — список сохранённых маркеров;
- `MarkerDbHelper.java` — локальная база данных;
- `activity_main.xml` — главный экран;
- `activity_marker_list.xml` — экран списка.

## Примечание

Приложение работает с открытой картой и не требует Google Maps API key.
