package org.management.shipping;

import org.management.college.Department;
import org.management.shipping.transport.Ship;
import org.management.shipping.transport.Truck;
import org.management.student.Student;

public class ShippingService {

    public void planDelivery(Department department) {

        for (Student student : department.getStudents()) {
            System.out.println("Notifying student " + student.name() + " about delivery");

            //Check if the student is located in USA
            if (student.address().contains("USA")) {
                Truck truck = new Truck(student.address());
                ship(truck, student.name());
            } else {
                Ship ship = new Ship(student.address());
                ship(ship, student.name());
            }

            System.out.println();
        }

    }

    public void ship(Ship transport, String studentName) {
        System.out.println("Student " + studentName + " is not located in USA. Proceeding with Ship shipping.");
        transport.deliver();
    }

    public void ship(Truck transport, String studentName) {
        System.out.println("Student " + studentName + " is located in USA. Proceeding with Truck shipping.");
        transport.deliver();
    }
}
