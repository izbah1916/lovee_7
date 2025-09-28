package org.ren1kron;

import java.util.Arrays;
import java.util.Date;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class CityPrompter {
    public static City prompt(Scanner sc) {
        try {
            System.out.println("=== Ввод City (пустая строка там, где допустим null; 'exit' для отмены) ===");

            // name
            String name;
            while (true) {
                System.out.print("Название города (name): ");
                if (!sc.hasNextLine()) return null;
                name = sc.nextLine().trim();
                if (name.equalsIgnoreCase("exit")) return null;
                if (!name.isEmpty()) break;
                System.out.println("Ошибка: пустая строка недопустима.");
            }

            // coordinates.x (Long <= 579)
            Long cx;
            while (true) {
                System.out.print("Координата X (Long, <= 579): ");
                if (!sc.hasNextLine()) return null;
                String s = sc.nextLine().trim();
                if (s.equalsIgnoreCase("exit")) return null;
                try {
                    cx = Long.parseLong(s);
                    if (cx <= 579L) break;
                    System.out.println("Ошибка: X должен быть <= 579.");
                } catch (NumberFormatException e) {
                    System.out.println("Ошибка: введите целое Long.");
                }
            }

            // coordinates.y (Double)
            Double cy;
            while (true) {
                System.out.print("Координата Y (Double): ");
                if (!sc.hasNextLine()) return null;
                String s = sc.nextLine().trim();
                if (s.equalsIgnoreCase("exit")) return null;
                try {
                    cy = Double.parseDouble(s);
                    break;
                } catch (NumberFormatException e) {
                    System.out.println("Ошибка: введите число Double.");
                }
            }

            // area (Integer > 0)
            Integer area;
            while (true) {
                System.out.print("Площадь (area, Integer > 0): ");
                if (!sc.hasNextLine()) return null;
                String s = sc.nextLine().trim();
                if (s.equalsIgnoreCase("exit")) return null;
                try {
                    area = Integer.parseInt(s);
                    if (area > 0) break;
                    System.out.println("Ошибка: > 0.");
                } catch (NumberFormatException e) {
                    System.out.println("Ошибка: введите Integer.");
                }
            }

            // population (Long > 0)
            Long population;
            while (true) {
                System.out.print("Население (population, Long > 0): ");
                if (!sc.hasNextLine()) return null;
                String s = sc.nextLine().trim();
                if (s.equalsIgnoreCase("exit")) return null;
                try {
                    population = Long.parseLong(s);
                    if (population > 0) break;
                    System.out.println("Ошибка: > 0.");
                } catch (NumberFormatException e) {
                    System.out.println("Ошибка: введите Long.");
                }
            }

            // metersAboveSeaLevel (Float, nullable)
            Float masl = null;
            while (true) {
                System.out.print("Высота над уровнем моря (metersAboveSeaLevel, Float) [ENTER=null]: ");
                if (!sc.hasNextLine()) return null;
                String s = sc.nextLine().trim();
                if (s.equalsIgnoreCase("exit")) return null;
                if (s.isEmpty()) break;
                try {
                    masl = Float.parseFloat(s);
                    break;
                } catch (NumberFormatException e) {
                    System.out.println("Ошибка: введите Float или ENTER.");
                }
            }

            // populationDensity (int > 0)
            int density;
            while (true) {
                System.out.print("Плотность населения (populationDensity, int > 0): ");
                if (!sc.hasNextLine()) return null;
                String s = sc.nextLine().trim();
                if (s.equalsIgnoreCase("exit")) return null;
                try {
                    density = Integer.parseInt(s);
                    if (density > 0) break;
                    System.out.println("Ошибка: > 0.");
                } catch (NumberFormatException e) {
                    System.out.println("Ошибка: введите int.");
                }
            }

            // agglomeration (float — примитив)
            float agglom;
            while (true) {
                System.out.print("Агломерация (agglomeration, float): ");
                if (!sc.hasNextLine()) return null;
                String s = sc.nextLine().trim();
                if (s.equalsIgnoreCase("exit")) return null;
                try {
                    agglom = Float.parseFloat(s);
                    break;
                } catch (NumberFormatException e) {
                    System.out.println("Ошибка: введите float.");
                }
            }

            // government (enum)
            Government government;
            while (true) {
                System.out.println("Government = " + Arrays.toString(Government.values()));
                System.out.print("Выберите government: ");
                if (!sc.hasNextLine()) return null;
                String s = sc.nextLine().trim();
                if (s.equalsIgnoreCase("exit")) return null;
                try {
                    government = Government.valueOf(s.toUpperCase());
                    break;
                } catch (IllegalArgumentException e) {
                    System.out.println("Ошибка: выберите из перечисленных.");
                }
            }

            // governor.height (Long > 0)
            Long h;
            while (true) {
                System.out.print("Рост губернатора (Long > 0): ");
                if (!sc.hasNextLine()) return null;
                String s = sc.nextLine().trim();
                if (s.equalsIgnoreCase("exit")) return null;
                try {
                    h = Long.parseLong(s);
                    if (h > 0) break;
                    System.out.println("Ошибка: > 0.");
                } catch (NumberFormatException e) {
                    System.out.println("Ошибка: введите Long.");
                }
            }

            // governor.birthday (Date, nullable; используем миллисекунды или пусто)
            Date bd = null;
            while (true) {
                System.out.print("День рождения губернатора (millis since epoch) [ENTER=null]: ");
                if (!sc.hasNextLine()) return null;
                String s = sc.nextLine().trim();
                if (s.equalsIgnoreCase("exit")) return null;
                if (s.isEmpty()) break;
                try {
                    bd = new Date(Long.parseLong(s));
                    break;
                } catch (NumberFormatException e) {
                    System.out.println("Ошибка: число миллисекунд или ENTER.");
                }
            }

            // Собираем City (id, creationDate заполнятся на сервере)
            City c = new City();
            c.setName(name);
            c.setCoordinates(new Coordinates(cx, cy));
            c.setCreationDate(new Date()); // временно, сервер перезапишет
            c.setArea(area);
            c.setPopulation(population);
            c.setMetersAboveSeaLevel(masl);
            c.setPopulationDensity(density);
            c.setAgglomeration(agglom);
            c.setGovernment(government);
            c.setGovernor(new Human(h, bd));
            return c;

        } catch (NoSuchElementException eof) {
            return null;
        }
    }
}
