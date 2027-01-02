cmake_minimum_required(VERSION 3.22.1)
project(novara C)

add_library(novara SHARED novara.c)
target_link_libraries(novara dl)
