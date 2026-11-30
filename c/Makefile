CC = gcc
CFLAGS = -Wall -Wextra -std=c99 -pedantic -g
TARGET = rotavital_ed

SRCS = main.c rotavital_tipos.c lista_estoque.c fila_requisicoes.c pilha_operacoes.c \
       compatibilidade.c indice_hash.c rota_vizinho.c alocacao.c testes_av2.c
OBJS = $(SRCS:.c=.o)

all: $(TARGET)

$(TARGET): $(OBJS)
	$(CC) $(CFLAGS) -o $(TARGET) $(OBJS)

%.o: %.c
	$(CC) $(CFLAGS) -c $< -o $@

run: $(TARGET)
	./$(TARGET)

valgrind: $(TARGET)
	valgrind --leak-check=full --error-exitcode=1 ./$(TARGET)

clean:
	rm -f $(OBJS) $(TARGET) $(TARGET).exe

