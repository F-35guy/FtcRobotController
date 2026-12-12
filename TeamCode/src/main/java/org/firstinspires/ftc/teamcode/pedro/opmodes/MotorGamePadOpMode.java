package org.firstinspires.ftc.teamcode.pedro.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.pedro.mechanisms.ProgBoardMotors;
@TeleOp
public class MotorGamePadOpMode extends OpMode {
    ProgBoardMotors board = new ProgBoardMotors();

    @Override
    public void init() {
        board.init(hardwareMap);
    }

    boolean lastA = false;
    boolean lastB = false;
    boolean shooterOn = false;
    boolean lastRightStickButton = false;
    boolean halfSpeed = false;

    @Override
    public void loop() {
        boolean currentRightStickButton = gamepad1.right_stick_button;
        if (currentRightStickButton && !lastRightStickButton) {
            halfSpeed = !halfSpeed;
        }
        lastRightStickButton = currentRightStickButton;

        double driveScale = halfSpeed ? 0.5 : 1.0;

        double strafe = gamepad1.right_stick_x * driveScale;
        // Inverting turn and straight
        double turn = -gamepad1.left_stick_x * driveScale;
        double straight = gamepad1.right_stick_y * driveScale;

        board.move(straight, strafe, turn);

        double strength = gamepad2.right_trigger;
        double reverse_intake = gamepad2.left_trigger;
        //board.intake(-reverse_intake);


        /*if(gamepad2.right_trigger >.1) {
            board.transfer(.6);
        }
        else {
            board.transfer(0);
        }*/
        if(gamepad1.a||strength > 0.1) {
            board.intake(1.0);
        } else if (reverse_intake > 0.1) {
            board.intake(-.6);
            //board.transfer(-0.6);
        } else {
            board.intake(0.0);
        }

        if(gamepad2.right_bumper||gamepad2.x) {
           // board.transfer(.6);
            //board.transferBlock(.5);
            board.intake(.6);
            if(shooterOn) {
                board.transfer(0.75);
                board.transferBlock(.26);
            }
        } else {
            board.transferBlock(0);
            board.transfer(0);
        }


        boolean currentA = gamepad2.a;
       // boolean currentB = gamepad2.b;

        // A = toggle full power
        if (currentA && !lastA) {
            shooterOn = !shooterOn;

            if (shooterOn) {
                board.shoot(0.5);
            } else {
                board.shoot(0);
            }
        }

        // B = toggle half power
       /* if (currentB && !lastB) {
            shooterOn = !shooterOn;

            if (shooterOn) {
                board.shoot(0.15);
            } else {
                board.shoot(0);
            }
        }*/

        lastA = currentA;
        //lastB = currentB;


        telemetry.addData("Strafe", strafe);
        telemetry.addData("Turn", turn);
        telemetry.addData("Straight", straight);
        telemetry.addData("Half Speed", halfSpeed);
        telemetry.addData("Motor rotations", board.getMotorRotations());
    }
}
