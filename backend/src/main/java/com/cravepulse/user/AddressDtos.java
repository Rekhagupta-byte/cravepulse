package com.cravepulse.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AddressDtos {

    private AddressDtos() {
    }

    public static class AddressRequest {
        @NotBlank @Size(max = 60)
        private String label;
        @NotBlank @Size(max = 200)
        private String line1;
        @Size(max = 200)
        private String line2;
        @NotBlank @Size(max = 100)
        private String city;
        @NotBlank @Size(max = 100)
        private String state;
        @NotBlank @Size(max = 20)
        private String postalCode;
        private boolean isDefault;

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public String getLine1() { return line1; }
        public void setLine1(String line1) { this.line1 = line1; }
        public String getLine2() { return line2; }
        public void setLine2(String line2) { this.line2 = line2; }
        public String getCity() { return city; }
        public void setCity(String city) { this.city = city; }
        public String getState() { return state; }
        public void setState(String state) { this.state = state; }
        public String getPostalCode() { return postalCode; }
        public void setPostalCode(String postalCode) { this.postalCode = postalCode; }
        public boolean isDefault() { return isDefault; }
        public void setDefault(boolean aDefault) { isDefault = aDefault; }
    }

    public static class AddressResponse {
        private Long id;
        private String label;
        private String line1;
        private String line2;
        private String city;
        private String state;
        private String postalCode;
        private boolean isDefault;

        public AddressResponse(Long id, String label, String line1, String line2,
                               String city, String state, String postalCode, boolean isDefault) {
            this.id = id;
            this.label = label;
            this.line1 = line1;
            this.line2 = line2;
            this.city = city;
            this.state = state;
            this.postalCode = postalCode;
            this.isDefault = isDefault;
        }

        public static AddressResponse from(Address a) {
            return new AddressResponse(a.getId(), a.getLabel(), a.getLine1(), a.getLine2(),
                    a.getCity(), a.getState(), a.getPostalCode(), a.isDefault());
        }

        public Long getId() { return id; }
        public String getLabel() { return label; }
        public String getLine1() { return line1; }
        public String getLine2() { return line2; }
        public String getCity() { return city; }
        public String getState() { return state; }
        public String getPostalCode() { return postalCode; }
        public boolean isDefault() { return isDefault; }
    }
}
