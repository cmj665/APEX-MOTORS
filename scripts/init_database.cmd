@echo off
setlocal
rem Send the original UTF-8 bytes to one MySQL session. Stop at the first SQL error.
pushd "%~dp0..\sql" || exit /b 1
for %%F in (01_create_database 02_create_tables 03_seed_brands 04_seed_categories 05_seed_cars 06_seed_car_images) do (
    if not exist "%%F.sql" (
        echo Missing %%F.sql
        popd
        exit /b 1
    )
)
(
    type 01_create_database.sql
    type 02_create_tables.sql
    type 03_seed_brands.sql
    type 04_seed_categories.sql
    type 05_seed_cars.sql
    type 06_seed_car_images.sql
    echo SELECT COUNT^(*^) AS table_count FROM information_schema.tables WHERE table_schema=DATABASE^(^);
    echo SELECT COUNT^(*^) AS brands FROM brand;
    echo SELECT COUNT^(*^) AS categories FROM category;
    echo SELECT COUNT^(*^) AS cars FROM car;
    echo SELECT COUNT^(*^) AS specs FROM car_spec;
    echo SELECT COUNT^(*^) AS images FROM car_image;
) | mysql --no-defaults --protocol=TCP --host=localhost --port=3306 --user=root --password --default-character-set=utf8mb4 --batch --show-warnings
set "result=%errorlevel%"
popd
exit /b %result%
