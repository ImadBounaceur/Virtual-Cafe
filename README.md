## Simple idea about the Virtual Café
A simple client-server application simulating a virtual café. Customers can interact with the café to place orders, check their order status, and collect their items. The server tracks all customer interactions in real-time.

I have put everything clear on the code ( the messages that shows when you are missing something) and this is the VIRTUAL CAFÉ.



## How to run the code 
[CHECK THE PORT NUMBER IT IS A MUST TO BE THE SAME SO YOU CAN RUN THE SERVER]

Open the terminal then compiler the two main classes : type javac Barista.java then press enter , type javac Cutomer.java then press enter, this will extract two files ( Barista.java + Cutomer.java)
Now you can run the code,first open two seperate terminals and by typing the command java Brista.java and java Customer.java ( RUN THE Barista.java FIRST BECAUSE IT IS THE SERVER THEN RUN THE CUSTOMER)
 

## How to navigate in the café
1-Simply the program will ask to type your name, type your name and press enter [John Cosm]
2-You have 3 options or commands now ( order, order status, collect, exit)

--order: YOU HAVE TO FOLLOW THE EXMAPLE THAT I WILL PROVIDE ( order [quantity of the order] [tea,coffee])example[order 3 coffees] or [order 3 coffees and 2 teas]
if you enter anything else it will show invalid command

--order status: when ever you try to enter this command it will print for you depending on the status(brewing area, tray area), if you ordered already or no because if you did not order yet it will say there is no order , anyways the server will let you know when the order is ready to collect the order.

--collect: if you use this command and the order is not ready yet ( you did not get a message from the server ) it will show that your order is not ready yet.

--exit: It's a  simple command to exit the café and it will printout a good bye message for you.

## Additional inforamtion
The serveur will track every move that's going on the café for example the when you order and want to track the order you can see the brewing area, tray area, how many cutomers are in the server.

If you want to enter multiple customers just open new terminal and follow the same instructions( directly type java Cutomer.java and press enter).


## IF YOU ATTEMP TO ENTER ANYTHING ELSE FROM THE COMMANDS PROVIDED IT WILL SHOW YOU A ERROR MESSAGE SO FOLLOW THE COMMANDS PROVIDED 

That's all enjoy :) .
